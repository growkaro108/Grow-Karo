#!/usr/bin/env bash
set -euo pipefail

# Usage:
#   ./nginx-security-audit-v2.sh               # default: docker compose logs for 'nginx'
#   ./nginx-security-audit-v2.sh --since 24h   # last 24 hours
#   ./nginx-security-audit-v2.sh --file /path/to/log.txt
#   ./nginx-security-audit-v2.sh --no-lookup   # skip online IP lookup (offline/fast mode)
#   ./nginx-security-audit-v2.sh --limit 30    # number of suspicious details to show (default: 20)

SINCE=""
LOG_FILE=""
SERVICE_NAME="nginx"
DO_LOOKUP=1
DETAIL_LIMIT=20

while [[ $# -gt 0 ]]; do
  case "$1" in
    --since)
      SINCE="$2"
      shift 2
      ;;
    --file)
      LOG_FILE="$2"
      shift 2
      ;;
    --service)
      SERVICE_NAME="$2"
      shift 2
      ;;
    --no-lookup)
      DO_LOOKUP=0
      shift 1
      ;;
    --limit)
      DETAIL_LIMIT="$2"
      shift 2
      ;;
    *)
      echo "Unknown option: $1"
      exit 1
      ;;
  esac
done

TMP_CLEAN="$(mktemp)"
TMP_ACCESS="$(mktemp)"
TMP_SUSP="$(mktemp)"
CACHE_DIR="${XDG_CACHE_HOME:-$HOME/.cache}/nginx-ip-cache"
mkdir -p "$CACHE_DIR"
trap 'rm -f "$TMP_CLEAN" "$TMP_ACCESS" "$TMP_SUSP"' EXIT

# Helper: IP lookup with local cache (TTL 24h = 86400s)
get_ip_meta() {
  local ip="$1"
  local cache_file="$CACHE_DIR/${ip}.txt"

  if [[ "$DO_LOOKUP" -eq 0 ]]; then
    printf "lookup-disabled"
    return
  fi

  if [[ -f "$cache_file" ]]; then
    local now mtime age
    now=$(date +%s)
    mtime=$(stat -c %Y "$cache_file" 2>/dev/null || echo "$now")
    age=$((now - mtime))
    if [[ "$age" -lt 86400 ]]; then
      cat "$cache_file"
      return
    fi
  fi

  local resp info
  resp=$(curl -sS --max-time 4 "https://ipinfo.io/${ip}/json" 2>/dev/null || true)
  info=$(printf '%s' "$resp" | awk -F'"' '
    /"country"/ {c=$4}
    /"city"/ {ci=$4}
    /"org"/ {o=$4}
    END {
      if (o == "" && c == "") print "unknown";
      else printf "%s | %s | %s", (c==""?"?":c), (ci==""?"?":ci), (o==""?"?":o);
    }
  ')

  if [[ "$info" == "unknown" ]] && command -v whois >/dev/null 2>&1; then
    info=$(whois "$ip" 2>/dev/null | awk -F':' '
      BEGIN { IGNORECASE=1; org=""; cntry="" }
      /^(org-name|orgname|netname|descr):/ && org=="" {
        gsub(/^[ \t]+|[ \t]+$/, "", $2)
        if ($2 != "") org=$2
      }
      /^country:/ && cntry=="" {
        gsub(/^[ \t]+|[ \t]+$/, "", $2)
        if ($2 != "" && $2 != "ZZ") cntry=$2
      }
      END {
        if (org=="" && cntry=="") print "whois-unknown";
        else printf "%s | ? | %s", (cntry==""?"?":cntry), (org==""?"?":org);
      }
    ')
    [[ -z "$info" ]] && info="whois-unknown"
  fi

  printf '%s' "$info" > "$cache_file"
  printf '%s' "$info"
}

# Helper: Detailed parser for suspicious requests (Time, Status, Method, Full Path, OS, Client, UA)
parse_suspicious_detail() {
  awk '
    {
      ip = $1;
      ts = "-"; status = "-"; method = "-"; path = "-"; ref = "-"; ua = "-";

      if (match($0, /\[([^\]]+)\]/, t)) {
        ts = t[1];
      }
      if (match($0, /"([A-Z]+) ([^"]+) [A-Za-z0-9.\/]+" ([0-9]{3})/, m)) {
        method = m[1]; path = m[2]; status = m[3];
      } else if (match($0, /"([A-Z]+) ([^"]+)" ([0-9]{3})/, m2)) {
        method = m2[1]; path = m2[2]; status = m2[3];
      }
      if (match($0, /"[^"]*" [0-9]{3} [^ ]+ "([^"]*)" "([^"]*)"/, u)) {
        ref = u[1];
        ua = u[2];
      }

      low = tolower(ua);

      if (low ~ /android/) os = "Android";
      else if (low ~ /iphone|ipad|ipod/) os = "iOS";
      else if (low ~ /windows nt 10\.0|windows nt 11|win64|wow64/) os = "Windows";
      else if (low ~ /macintosh|mac os x/) os = "macOS";
      else if (low ~ /linux|x11|ubuntu|debian|kali/) os = "Linux";
      else if (ua == "" || ua == "-") os = "Empty/-";
      else os = "Other/Bot";

      if (low ~ /curl/) br = "curl";
      else if (low ~ /python-requests|python|urllib|aiohttp/) br = "Python";
      else if (low ~ /go-http-client/) br = "Go-HTTP";
      else if (low ~ /sqlmap|nikto|nmap|masscan|zgrab|nuclei|gobuster|dirbuster/) br = "Scanner";
      else if (low ~ /edg\//) br = "Edge";
      else if (low ~ /opr\/|opera/) br = "Opera";
      else if (low ~ /chrome\// && low !~ /chromium|edg\//) br = "Chrome";
      else if (low ~ /firefox\//) br = "Firefox";
      else if (low ~ /safari\// && low !~ /chrome\//) br = "Safari";
      else if (ua == "" || ua == "-") br = "None";
      else br = "Other";

      printf "IP: %s | Time: %s | Status: %s | Req: %s %s | OS: %s | Client: %s | Ref: %s | UA: %s",
        ip, ts, status, method, path, os, br, ref, ua;
    }
  '
}

# Helper: Compact parser for error summary
parse_line_compact() {
  awk '
    {
      ip = $1;
      status = "-"; method = "-"; path = "-"; ua = "-";
      if (match($0, /"([A-Z]+) ([^ "]+)[^"]*" ([0-9]{3})/, m)) {
        method = m[1]; path = m[2]; status = m[3];
      }
      if (match($0, /"[^"]*" [0-9]{3} [^ ]+ "[^"]*" "([^"]*)"/, u)) {
        ua = u[1];
      }
      low = tolower(ua);

      if (low ~ /android/) os = "Android";
      else if (low ~ /iphone|ipad|ipod/) os = "iOS";
      else if (low ~ /windows nt 10\.0|windows nt 11|win64|wow64/) os = "Windows";
      else if (low ~ /macintosh|mac os x/) os = "macOS";
      else if (low ~ /linux|x11|ubuntu|debian|kali/) os = "Linux";
      else if (ua == "" || ua == "-") os = "Empty/-";
      else os = "Other/Bot";

      if (low ~ /curl/) br = "curl";
      else if (low ~ /python-requests|python|urllib|aiohttp/) br = "Python";
      else if (low ~ /go-http-client/) br = "Go-HTTP";
      else if (low ~ /sqlmap|nikto|nmap|masscan|zgrab|nuclei|gobuster|dirbuster/) br = "Scanner";
      else if (low ~ /edg\//) br = "Edge";
      else if (low ~ /opr\/|opera/) br = "Opera";
      else if (low ~ /chrome\// && low !~ /chromium|edg\//) br = "Chrome";
      else if (low ~ /firefox\//) br = "Firefox";
      else if (low ~ /safari\// && low !~ /chrome\//) br = "Safari";
      else if (ua == "" || ua == "-") br = "None";
      else br = "Other";

      printf "%-15s | %-3s | %-4s | %-34s | OS:%-8s | Client:%-8s", ip, status, method, substr(path,1,34), os, br;
    }
  '
}

# 1. Logs load karke service/container prefix ('name | ') hatana
if [[ -n "$LOG_FILE" ]]; then
  sed -E 's/^[^|]+\|\s*//' "$LOG_FILE" > "$TMP_CLEAN"
else
  if [[ -n "$SINCE" ]]; then
    docker compose logs --no-color --since "$SINCE" "$SERVICE_NAME" 2>&1 \
      | sed -E 's/^[^|]+\|\s*//' > "$TMP_CLEAN"
  else
    docker compose logs --no-color "$SERVICE_NAME" 2>&1 \
      | sed -E 's/^[^|]+\|\s*//' > "$TMP_CLEAN"
  fi
fi

# 2. Sirf HTTP access lines alag karna
grep -E '"[A-Z]+ [^"]+" [0-9]{3} ' "$TMP_CLEAN" > "$TMP_ACCESS" || true

TOTAL_LINES=$(wc -l < "$TMP_CLEAN" | tr -d ' ')
TOTAL_ACCESS=$(wc -l < "$TMP_ACCESS" | tr -d ' ')
NON_ACCESS=$((TOTAL_LINES - TOTAL_ACCESS))

# 3. Suspicious lines nikalna
grep -iE '\.env|\.git|wp-admin|wp-login|phpmyadmin|xmlrpc|etc/passwd|\.\./|union(\+|%20)select|select(\+|%20).*from|<script|sqlmap|nikto|nmap|masscan|zgrab|acunetix|dirbuster|gobuster|"[^"]*" (401|403|429) |"-"\s*$' \
  "$TMP_ACCESS" > "$TMP_SUSP" || true

TOTAL_SUSP=$(wc -l < "$TMP_SUSP" | tr -d ' ')
UNIQUE_IPS=$(awk '{print $1}' "$TMP_ACCESS" | sort -u | wc -l | tr -d ' ')

echo "============================================================"
echo " NGINX LOG SUMMARY REPORT"
echo " Generated : $(date '+%Y-%m-%d %H:%M:%S %Z')"
[[ -n "$SINCE" ]] && echo " Window    : Last $SINCE"
[[ -n "$LOG_FILE" ]] && echo " Source    : $LOG_FILE" || echo " Source    : docker compose ($SERVICE_NAME)"
echo "============================================================"
printf " Total Log Lines       : %s\n" "$TOTAL_LINES"
printf " HTTP Access Requests  : %s\n" "$TOTAL_ACCESS"
printf " Non-Access / Startup  : %s\n" "$NON_ACCESS"
printf " Unique Client IPs     : %s\n" "$UNIQUE_IPS"
printf " Suspicious Requests   : %s\n" "$TOTAL_SUSP"
echo ""

echo "--- 1. HTTP Status Codes ---"
if [[ "$TOTAL_ACCESS" -gt 0 ]]; then
  awk 'match($0, /"[^"]*" ([0-9]{3}) /, m) { c[m[1]]++ } END { for (s in c) printf "  %-8s : %s\n", s, c[s] }' "$TMP_ACCESS" | sort -k3 -nr
else
  echo "  No HTTP access lines found."
fi
echo ""

echo "--- 2. HTTP Methods ---"
if [[ "$TOTAL_ACCESS" -gt 0 ]]; then
  awk 'match($0, /"([A-Z]+) /, m) { c[m[1]]++ } END { for (k in c) printf "  %-8s : %s\n", k, c[k] }' "$TMP_ACCESS" | sort -k3 -nr
else
  echo "  None"
fi
echo ""

echo "--- 3. Top 10 Client IPs (with Location & Org/ASN) ---"
if [[ "$TOTAL_ACCESS" -gt 0 ]]; then
  while read -r cnt ip; do
    meta="$(get_ip_meta "$ip")"
    printf "  %8s | %-15s | %s\n" "$cnt" "$ip" "$meta"
  done < <(awk '{ c[$1]++ } END { for (ip in c) printf "%d %s\n", c[ip], ip }' "$TMP_ACCESS" | sort -nr | head -n 10)
else
  echo "  None"
fi
echo ""

echo "--- 4. Top 10 Requested Paths ---"
if [[ "$TOTAL_ACCESS" -gt 0 ]]; then
  awk 'match($0, /"[A-Z]+ ([^ "]+)/, m) { c[m[1]]++ } END { for (p in c) printf "  %8d  %s\n", c[p], p }' "$TMP_ACCESS" | sort -nr | head -n 10
else
  echo "  None"
fi
echo ""

echo "--- 5. Top 10 Suspicious IPs (with Location & Org/ASN) ---"
if [[ "$TOTAL_SUSP" -gt 0 ]]; then
  while read -r cnt ip; do
    meta="$(get_ip_meta "$ip")"
    printf "  %6s hits | %-15s | %s\n" "$cnt" "$ip" "$meta"
  done < <(awk '{ c[$1]++ } END { for (ip in c) printf "%d %s\n", c[ip], ip }' "$TMP_SUSP" | sort -nr | head -n 10)
else
  echo "  No suspicious requests matched."
fi
echo ""

echo "--- 6. Suspicious Requests Details (Latest ${DETAIL_LIMIT}) ---"
if [[ "$TOTAL_SUSP" -gt 0 ]]; then
  idx=0
  while IFS= read -r line; do
    idx=$((idx + 1))
    ip=$(printf '%s\n' "$line" | awk '{print $1}')
    meta=$(get_ip_meta "$ip")
    detail=$(printf '%s\n' "$line" | parse_suspicious_detail)
    printf "  [%02d] %s | Geo/ISP: %s\n" "$idx" "$detail" "$meta"
  done < <(tail -n "$DETAIL_LIMIT" "$TMP_SUSP")
else
  echo "  None"
fi
echo ""

echo "--- 7. Latest 15 Non-2xx/3xx Responses (401/403/404/500/499) ---"
ERR_LINES=$(grep -E '"[^"]*" (401|403|404|500|499) ' "$TMP_ACCESS" | tail -n 15 || true)
if [[ -n "$ERR_LINES" ]]; then
  while IFS= read -r line; do
    ip=$(printf '%s\n' "$line" | awk '{print $1}')
    meta=$(get_ip_meta "$ip")
    parsed=$(printf '%s\n' "$line" | parse_line_compact)
    printf "  %s | (%s)\n" "$parsed" "$meta"
  done <<< "$ERR_LINES"
else
  echo "  None"
fi
echo "============================================================"