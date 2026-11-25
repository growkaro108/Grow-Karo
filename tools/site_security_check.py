#!/usr/bin/env python3
"""
site_security_check.py - quick, non-destructive security health check for a website.

Sirf APNI website par chalao (ya jiski likhit permission ho).
Sirf Python 3.8+ chahiye, koi extra package install nahi karna.

Usage:
    python3 site_security_check.py https://growwkaro.com
    python3 site_security_check.py https://growwkaro.com --origin-ip 222.167.207.109
    python3 site_security_check.py https://growwkaro.com --rate-test
    python3 site_security_check.py https://growwkaro.com --path /api/admin/user/all --path /api/admin/reports

Exit code: 0 = no FAIL, 1 = at least one FAIL, 2 = invalid target / unreachable.
"""
import argparse
import concurrent.futures as cf
import re
import secrets
import socket
import ssl
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timezone

UA = "Mozilla/5.0 (compatible; own-site-security-check/1.0)"
USE_COLOR = sys.stdout.isatty()
C = {
    "PASS": "\033[92m",
    "WARN": "\033[93m",
    "FAIL": "\033[91m",
    "INFO": "\033[96m",
    "END": "\033[0m",
}

results = []  # (level, title, detail)


def add(level, title, detail=""):
    results.append((level, title, detail))
    tag = f"{C[level]}{level:<4}{C['END']}" if USE_COLOR else f"{level:<4}"
    print(f"[{tag}] {title}" + (f"\n       -> {detail}" if detail else ""))


def section(name):
    print(f"\n=== {name} ===")


# ---------------------------------------------------------------- HTTP helper
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *a, **k):
        return None


class Resp:
    def __init__(self, status=None, headers=None, body=b"", error=None):
        self.status, self.headers, self.body, self.error = status, headers, body, error

    def h(self, name, default=""):
        return (self.headers.get(name) if self.headers else None) or default


VERIFY = {"on": True}


def fetch(url, method="GET", headers=None, timeout=10, max_bytes=65536):
    ctx = ssl.create_default_context()
    if not VERIFY["on"]:
        ctx.check_hostname = False
        ctx.verify_mode = ssl.CERT_NONE
    opener = urllib.request.build_opener(NoRedirect, urllib.request.HTTPSHandler(context=ctx))
    req = urllib.request.Request(
        url,
        method=method,
        headers={"User-Agent": UA, **(headers or {})},
    )
    try:
        r = opener.open(req, timeout=timeout)
        return Resp(r.status, r.headers, r.read(max_bytes))
    except urllib.error.HTTPError as e:
        try:
            body = e.read(max_bytes)
        except Exception:
            body = b""
        return Resp(e.code, e.headers, body)
    except Exception as e:  # DNS, timeout, TLS ...
        return Resp(error=e)


# ---------------------------------------------------------------- checks
def check_tls(host, port, scheme):
    section("1. HTTPS / TLS")
    if scheme != "https":
        add(
            "FAIL",
            "Site is served over plain HTTP",
            "Traffic (passwords, tokens) is not encrypted. Enable HTTPS (Let's Encrypt).",
        )

    # http -> https redirect check
    r = fetch(f"http://{host}/", timeout=8)
    if r.error:
        add("INFO", "Port 80 not reachable / no HTTP response", str(r.error)[:100])
    elif r.status in (301, 302, 307, 308) and r.h("Location").startswith("https://"):
        add("PASS", f"HTTP redirects to HTTPS ({r.status})")
    elif scheme == "https":
        add(
            "FAIL",
            "HTTP does not redirect to HTTPS",
            f"status {r.status}, Location: {r.h('Location') or '-'}",
        )

    # cert + protocol check
    tls_port = port if scheme == "https" else 443
    try:
        ctx = ssl.create_default_context()
        with socket.create_connection((host, tls_port), timeout=8) as s:
            with ctx.wrap_socket(s, server_hostname=host) as t:
                cert, ver = t.getpeercert(), t.version()
        days = (ssl.cert_time_to_seconds(cert["notAfter"]) - time.time()) / 86400
        if days < 0:
            add("FAIL", "TLS certificate EXPIRED", cert["notAfter"])
        elif days < 14:
            add("WARN", f"TLS certificate expires in {int(days)} days", "Renew soon (certbot renew).")
        else:
            add("PASS", f"TLS certificate valid, {int(days)} days left")
        if ver in ("TLSv1.2", "TLSv1.3"):
            add("PASS", f"TLS protocol: {ver}")
        else:
            add("FAIL", f"Weak TLS protocol negotiated: {ver}")
    except ssl.SSLCertVerificationError as e:
        add("FAIL", "TLS certificate is NOT trusted / hostname mismatch", str(e)[:120])
        VERIFY["on"] = False
    except (ConnectionError, socket.timeout, OSError) as e:
        if scheme == "https":
            add("FAIL", f"HTTPS (port {tls_port}) not reachable", str(e)[:100])
        else:
            add("FAIL", "HTTPS is not enabled on this site", f"Port {tls_port} closed.")


def check_headers(base):
    section("2. Security headers")
    r = fetch(base + "/")
    if r.error:
        add("FAIL", "Could not fetch home page", str(r.error)[:120])
        return None
    https = base.startswith("https://")
    need = [
        (
            "X-Content-Type-Options",
            lambda v: v.lower() == "nosniff",
            "Add: X-Content-Type-Options nosniff",
        ),
        (
            "Referrer-Policy",
            lambda v: bool(v),
            "Add: Referrer-Policy strict-origin-when-cross-origin",
        ),
        (
            "Permissions-Policy",
            lambda v: bool(v),
            'Add: Permissions-Policy "camera=(), microphone=(), geolocation=()"',
        ),
    ]
    if https:
        need.insert(
            0,
            (
                "Strict-Transport-Security",
                lambda v: "max-age" in v.lower(),
                "Add HSTS (only on HTTPS server block).",
            ),
        )
    for name, ok, fix in need:
        v = r.h(name)
        add("PASS" if ok(v) else "WARN", f"{name}: {v or 'missing'}", "" if ok(v) else fix)

    csp = r.h("Content-Security-Policy")
    xfo = r.h("X-Frame-Options")
    if "frame-ancestors" in csp.lower() or xfo:
        add("PASS", "Clickjacking protection present", xfo or "CSP frame-ancestors")
    else:
        add("WARN", "No clickjacking protection", "Add: X-Frame-Options SAMEORIGIN")

    add(
        "PASS" if csp else "INFO",
        "Content-Security-Policy: " + ("present" if csp else "missing"),
        "" if csp else "Optional but recommended; test in Report-Only mode first (Next.js uses inline scripts).",
    )

    section("3. Information leaks")
    leaks = []
    for hn in ("Server", "X-Powered-By", "X-AspNet-Version", "X-Generator"):
        v = r.h(hn)
        if v and (hn != "Server" or re.search(r"\d", v)):
            leaks.append(f"{hn}: {v}")
    leaks += [f"{k}: {v}" for k, v in (r.headers or {}).items() if k.lower().startswith("x-nextjs")]
    if leaks:
        add("WARN", "Server reveals technology details", "; ".join(leaks))
    else:
        add("PASS", "No obvious version / framework headers")
    return r


SENSITIVE = [
    # path, validator(body), severity, label
    ("/.env", lambda b: re.search(rb"^[A-Za-z0-9_]+\s*=", b, re.M), "FAIL", ".env file (passwords/API keys)"),
    ("/.env.production", lambda b: re.search(rb"^[A-Za-z0-9_]+\s*=", b, re.M), "FAIL", ".env.production"),
    ("/.env.local", lambda b: re.search(rb"^[A-Za-z0-9_]+\s*=", b, re.M), "FAIL", ".env.local"),
    ("/.env.backup", lambda b: re.search(rb"^[A-Za-z0-9_]+\s*=", b, re.M), "FAIL", ".env.backup"),
    ("/.git/HEAD", lambda b: b.startswith(b"ref:"), "FAIL", "Git repository (source code leak)"),
    ("/.git/config", lambda b: b"[core]" in b, "FAIL", "Git config"),
    ("/.aws/credentials", lambda b: b"aws_access_key" in b.lower(), "FAIL", "AWS credentials"),
    ("/.DS_Store", lambda b: b.startswith(b"\x00\x00\x00\x01Bud1"), "WARN", ".DS_Store (file names leak)"),
    ("/docker-compose.yml", lambda b: b"services:" in b, "FAIL", "docker-compose.yml"),
    ("/phpinfo.php", lambda b: b"phpinfo" in b.lower(), "FAIL", "phpinfo()"),
    ("/server-status", lambda b: b"Apache Server Status" in b, "FAIL", "Apache server-status"),
    ("/actuator", lambda b: b"_links" in b, "FAIL", "Spring Boot actuator"),
    ("/actuator/env", lambda b: b"propertySources" in b, "FAIL", "Spring actuator /env (secrets)"),
    ("/actuator/heapdump", lambda b: len(b) > 0, "FAIL", "Spring actuator heapdump"),
    ("/h2-console", lambda b: b"h2" in b.lower(), "FAIL", "H2 database console"),
    ("/v3/api-docs", lambda b: b'"openapi"' in b or b'"swagger"' in b, "WARN", "OpenAPI docs publicly visible"),
    ("/swagger-ui/index.html", lambda b: b"swagger" in b.lower(), "WARN", "Swagger UI publicly visible"),
    ("/swagger-ui.html", lambda b: b"swagger" in b.lower(), "WARN", "Swagger UI publicly visible"),
]


def check_exposed(base):
    section("4. Exposed files / endpoints")
    rnd = fetch(f"{base}/{secrets.token_hex(6)}-not-here")
    if rnd.status == 200:
        add("INFO", "Site returns 200 for unknown URLs (catch-all)", "Using content signatures to avoid false alarms.")
    found = 0

    def probe(item):
        path, valid, sev, label = item
        return item, fetch(base + path, max_bytes=8192)

    with cf.ThreadPoolExecutor(6) as ex:
        for (path, valid, sev, label), r in ex.map(probe, SENSITIVE):
            if r.error or r.status != 200 or not r.body:
                continue
            try:
                hit = bool(valid(r.body))
            except Exception:
                hit = False
            if hit:
                found += 1
                add(sev, f"EXPOSED: {path}  ({label})", "Block it in nginx (return 404/444) and rotate any secrets inside.")
    if not found:
        add("PASS", f"None of {len(SENSITIVE)} common sensitive paths are exposed")

    section("5. Directory listing")
    r = fetch(base + "/uploads/")
    if r.status == 200 and re.search(rb"Index of|<title>Directory listing", r.body, re.I):
        add("FAIL", "Directory listing enabled on /uploads/", "Set 'autoindex off;' in nginx.")
    else:
        add("PASS", "No directory listing on /uploads/")


def check_private_api(base, extra):
    section("6. Private / admin API without login")
    paths = ["/api/admin/user/all?page=1&size=1&query=", "/api/admin/activity-logs", "/api/admin/users"] + extra
    exposed = False
    for p in paths:
        r = fetch(base + p, headers={"Accept": "application/json"})
        if r.error:
            continue
        ctype = r.h("Content-Type").lower()
        if r.status == 200 and ("json" in ctype or r.body[:1] in (b"{", b"[")):
            exposed = True
            add(
                "FAIL",
                f"{p} returns data WITHOUT authentication",
                "Critical: enforce login + admin role in backend (and IP allow-list in nginx).",
            )
        elif r.status in (401, 403):
            add("PASS", f"{p} -> {r.status} (protected)")
        elif r.status == 404:
            add("INFO", f"{p} -> 404 (path not found, ignore if route name differs)")
        else:
            add("INFO", f"{p} -> {r.status}")
    if not exposed:
        add("PASS", "No admin endpoint answered without credentials")


def check_cookies(home):
    section("7. Cookies")
    cookies = home.headers.get_all("Set-Cookie") if home and home.headers else []
    if not cookies:
        add("INFO", "No cookies set on home page (auth cookies are checked only if present here)")
        return
    for c in cookies:
        name = c.split("=")[0]
        low = c.lower()
        miss = [
            f
            for f, k in (("Secure", "secure"), ("HttpOnly", "httponly"), ("SameSite", "samesite"))
            if k not in low
        ]
        add("PASS" if not miss else "WARN", f"Cookie '{name}'", "" if not miss else "missing: " + ", ".join(miss))


def check_cors_methods(base, api_path):
    section("8. CORS and HTTP methods")
    evil = "https://evil.example"
    for p in ("/", api_path):
        r = fetch(base + p, headers={"Origin": evil})
        if r.error:
            continue
        acao = r.h("Access-Control-Allow-Origin")
        acac = r.h("Access-Control-Allow-Credentials").lower()
        if acao == evil and acac == "true":
            add(
                "FAIL",
                f"CORS reflects any Origin WITH credentials on {p}",
                "Any website can read logged-in user data. Use an allow-list.",
            )
        elif acao == evil:
            add("WARN", f"CORS reflects arbitrary Origin on {p}", "Use an explicit allow-list.")
        elif acao == "*":
            add("WARN", f"CORS is '*' on {p}", "OK for public data only.")
        else:
            add("PASS", f"CORS does not trust unknown origins on {p}")

    r = fetch(base + "/", method="TRACE")
    if r.status == 200:
        add("FAIL", "HTTP TRACE method is enabled")
    else:
        add("PASS", f"TRACE method not allowed ({r.status or 'closed'})")


PORTS = {
    22: ("SSH", "INFO"),
    3000: ("Next.js frontend", "FAIL"),
    4000: ("Backend API", "FAIL"),
    5432: ("PostgreSQL", "FAIL"),
    3306: ("MySQL/MariaDB", "FAIL"),
    6379: ("Redis", "FAIL"),
    27017: ("MongoDB", "FAIL"),
    9200: ("Elasticsearch", "FAIL"),
    8080: ("Alt HTTP / admin", "WARN"),
}


def check_ports(host):
    section("9. Publicly open internal ports")
    try:
        ip = socket.gethostbyname(host)
    except OSError as e:
        add("WARN", "Could not resolve host", str(e))
        return

    def probe(port):
        try:
            with socket.create_connection((ip, port), timeout=2.5):
                return port, True
        except OSError:
            return port, False

    with cf.ThreadPoolExecutor(9) as ex:
        res = dict(ex.map(probe, PORTS))

    bad = False
    for port, (name, sev) in PORTS.items():
        if res[port]:
            if sev == "INFO":
                add(
                    "INFO",
                    f"Port {port} ({name}) is open",
                    "Make sure password login is disabled and only SSH keys work (and consider fail2ban).",
                )
            else:
                bad = True
                add(
                    sev,
                    f"Port {port} ({name}) is open to the internet on {ip}",
                    "Bind to 127.0.0.1 / docker network only, or block in firewall.",
                )
    if not bad:
        add("PASS", f"No internal service ports exposed on {ip}")
    add(
        "INFO",
        "If the site is behind Cloudflare/CDN, this tested the CDN. Use --origin-ip <server IP> to test your real server.",
    )


def check_rate(base, api_path):
    section("10. Rate limiting (optional test)")
    url = base + api_path + "/__rl_probe__"

    def one(_):
        return fetch(url, timeout=8, max_bytes=256).status

    with cf.ThreadPoolExecutor(30) as ex:
        codes = list(ex.map(one, range(100)))
    n429 = codes.count(429)
    if n429:
        add("PASS", f"Rate limiting works: {n429}/100 rapid requests got 429")
    else:
        add(
            "WARN",
            "No rate limiting detected on API",
            f"100 rapid requests -> status codes {sorted(set(c for c in codes if c))}",
        )


# ---------------------------------------------------------------- main
def main():
    ap = argparse.ArgumentParser(
        description="Non-destructive website security check (use only on your own site)."
    )
    ap.add_argument("url", help="e.g. https://growwkaro.com")
    ap.add_argument("--origin-ip", help="real server IP for the open-port check (if behind CDN)")
    ap.add_argument("--api-path", default="/api", help="API prefix (default /api)")
    ap.add_argument("--path", action="append", default=[], help="extra private endpoint that must return 401/403")
    ap.add_argument("--no-ports", action="store_true", help="skip port check")
    ap.add_argument("--rate-test", action="store_true", help="send ~100 quick requests to test rate limiting")
    a = ap.parse_args()

    url = a.url if "://" in a.url else "https://" + a.url
    u = urllib.parse.urlparse(url)
    host, scheme = u.hostname, u.scheme
    if not host or scheme not in ("http", "https"):
        print("Invalid URL. Provide a valid http:// or https:// URL.", file=sys.stderr)
        sys.exit(2)

    base = f"{scheme}://{u.netloc}"
    port = u.port or (443 if scheme == "https" else 80)

    print(f"Security check for {base}   ({datetime.now(timezone.utc):%Y-%m-%d %H:%M UTC})")
    print("Only run this against sites you own or have permission to test.")

    check_tls(host, port, scheme)
    home = check_headers(base)
    if home is None:
        print("\nSite not reachable, stopping.")
        sys.exit(2)

    check_exposed(base)
    check_private_api(base, a.path)
    check_cookies(home)
    check_cors_methods(base, a.api_path + "/health")
    if not a.no_ports:
        check_ports(a.origin_ip or host)
    if a.rate_test:
        check_rate(base, a.api_path)

    fails = sum(1 for r in results if r[0] == "FAIL")
    warns = sum(1 for r in results if r[0] == "WARN")
    passes = sum(1 for r in results if r[0] == "PASS")
    score = max(0, 100 - 15 * fails - 4 * warns)
    grade = (
        "A"
        if score >= 90
        else "B"
        if score >= 75
        else "C"
        if score >= 55
        else "D"
        if score >= 35
        else "F"
    )

    print("\n" + "=" * 50)
    print(f"RESULT: {passes} passed, {warns} warnings, {fails} failed   |   Score {score}/100 (grade {grade})")
    if fails:
        print("\nFix these first:")
        for lvl, t, d in results:
            if lvl == "FAIL":
                print(f"  - {t}" + (f"  [{d}]" if d else ""))
    print("\nNote: this is a quick external check, not a full penetration test.")
    sys.exit(1 if fails else 0)


if __name__ == "__main__":
    main()