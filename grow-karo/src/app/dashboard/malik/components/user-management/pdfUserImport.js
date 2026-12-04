const FIELD_LABELS = [
  { key: "name", pattern: /full\s*name/i },
  { key: "fatherName", pattern: /father(?:['’]?s)?\s+name/i },
  { key: "dob", pattern: /(?:d\.?\s*o\.?\s*b\.?|date\s+of\s+birth)/i },
  { key: "address", pattern: /\baddress\b/i },
  { key: "maritalStatus", pattern: /\bmarital\s+status\b/i },
  { key: "nomineeName", pattern: /nominee\s+name/i },
  {
    key: "nomineeAadhaar",
    pattern: /nominee\s+(?:aadhaar|aadhar)\s*(?:no\.?|number)/i,
  },
  {
    key: "nomineePhone",
    pattern: /nominee\s+(?:mob(?:ile)?|phone)\.?\s*(?:no\.?|number)/i,
  },
  { key: "relation", pattern: /\brelation\b/i },
  { key: "email", pattern: /\be[\s-]?mail\b/i },
  {
    key: "phone",
    pattern:
      /\b(?:mob(?:ile)?|phone)(?:\s*(?:no|number))?\.?\s*[:\-–—]?\s*(\+?\d[\d\s-]{8,14}\d)\b/i,
  },
  {
    key: "aadharNo",
    pattern: /\b(?:aadhaar|aadhar)\s*(?:no\.?|number)/i,
  },
  {
    key: "accountHolderName",
    pattern: /\b(?:a\/c|account)\s*holder\s*name/i,
  },
  { key: "accountNumber", pattern: /\baccount\s*(?:no\.?|number)/i },
  { key: "ifsc", pattern: /\bifsc\b/i },
];

function extractLabeledValues(text) {
  const matches = [];

  FIELD_LABELS.forEach(({ key, pattern }) => {
    for (const match of text.matchAll(
      new RegExp(pattern.source, `${pattern.flags}g`),
    )) {
      if (
        (key === "phone" || key === "aadharNo") &&
        /nominee\s*$/i.test(
          text.slice(Math.max(0, match.index - 12), match.index),
        )
      ) {
        continue;
      }

      matches.push({
        key,
        start: match.index,
        end: match.index + match[0].length,
        value: match[1],
      });
      break;
    }
  });

  matches.sort((a, b) => a.start - b.start);
  return Object.fromEntries(
    matches.map((match, index) => {
      const next = matches[index + 1];
      const value =
        match.value ??
        text.slice(match.end, next?.start ?? text.length);
      return [
        match.key,
        value
          .replace(/^\s*[-:–]\s*/, "")
          .trim(),
      ];
    }),
  );
}

function normalizeDate(value) {
  const match = value.match(/\b(\d{1,2})[/-](\d{1,2})[/-](\d{4})\b/);
  if (!match) return "";

  const [, day, month, year] = match;
  const parsed = new Date(Number(year), Number(month) - 1, Number(day));
  if (
    parsed.getFullYear() !== Number(year) ||
    parsed.getMonth() !== Number(month) - 1 ||
    parsed.getDate() !== Number(day)
  ) {
    return "";
  }

  return `${year}-${month.padStart(2, "0")}-${day.padStart(2, "0")}`;
}

function digitsOnly(value, expectedLength) {
  const digits = value.replace(/\D/g, "");
  return digits.length === expectedLength ? digits : "";
}

function parseMaritalStatus(text) {
  const section = text.match(
    /\bmarital\s+status\b([\s\S]{0,100}?)(?=\baadhaar|\bnominee\b|$)/i,
  )?.[1];
  if (!section) return "";

  const statusMatches = [
    ...section.matchAll(/\b(Single|Married|Widowed|Divorced)\b/gi),
  ];

  for (const match of statusMatches) {
    const status = match[1];
    const index = match.index;
    const before = section.slice(Math.max(0, index - 12), index);
    const after = section.slice(
      index + status.length,
      index + status.length + 12,
    );
    const checkedBefore = /(?:\[\s*[xX]\s*\]|[☑☒✓✔√]|\b[xX]\b)\s*$/i.test(
      before,
    );
    const checkedAfter = /^\s*(?:\[\s*[xX]\s*\]|[☑☒✓✔√]|\b[xX]\b)/i.test(after);
    const hasLaterOption = statusMatches.some((option) => option.index > index);
    if (checkedBefore || (checkedAfter && !hasLaterOption)) return status;
  }

  return "";
}

function parseUserFields(text) {
  const normalizedText = text.replace(/\s+/g, " ").trim();
  const values = extractLabeledValues(normalizedText);
  const fields = {};

  const assign = (key, value) => {
    if (value) fields[key] = value;
  };

  assign("name", values.name);
  assign("dob", normalizeDate(values.dob ?? ""));
  assign("maritalStatus", parseMaritalStatus(normalizedText));
  assign("address", values.address);
  assign("aadharNo", digitsOnly(values.aadharNo ?? "", 12));
  assign(
    "email",
    values.email?.match(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/i)?.[0] ?? "",
  );
  assign("phone", digitsOnly(values.phone ?? "", 10));
  assign("nominee.name", values.nomineeName);
  assign("nominee.aadharNo", digitsOnly(values.nomineeAadhaar ?? "", 12));
  assign("nominee.mobileNo", digitsOnly(values.nomineePhone ?? "", 10));
  assign("guardian.name", values.fatherName);
  if (values.fatherName) fields["guardian.relation"] = "Father";

  const relation = values.relation?.match(
    /\b(Father|Mother|Husband|Wife|Brother|Sister|Son|Daughter|Uncle)\b/i,
  )?.[0];
  assign(
    "nominee.relation",
    relation ? relation[0].toUpperCase() + relation.slice(1).toLowerCase() : "",
  );
  const accountNumber = values.accountNumber?.match(/\b\d{9,18}\b/)?.[0];
  const ifscValue = values.ifsc ?? "";
  const ifscCode =
    ifscValue.match(/\b[A-Z]{4}0[A-Z0-9]{6}\b/i)?.[0]?.toUpperCase() ?? "";
  const bankName = ifscValue.match(/\(([^)]+)\)/)?.[1]?.trim();
  const accountHolderName = values.accountHolderName;

  if (accountNumber && ifscCode && bankName && accountHolderName) {
    assign("accountNumber", accountNumber);
    assign("ifscCode", ifscCode);
    assign("bankName", bankName);
    assign("accountHolderName", accountHolderName);
  }

  return fields;
}

async function getPdfText(pdf) {
  const pages = [];
  for (let pageNumber = 1; pageNumber <= pdf.numPages; pageNumber += 1) {
    const page = await pdf.getPage(pageNumber);
    const content = await page.getTextContent();
    pages.push(content.items.map((item) => item.str).join(" "));
  }
  return pages.join("\n");
}

async function loadPdfJs() {
  const pdfjs = await import("pdfjs-dist/build/pdf.mjs");
  pdfjs.GlobalWorkerOptions.workerSrc = new URL(
    "pdfjs-dist/build/pdf.worker.min.mjs",
    import.meta.url,
  ).toString();
  return pdfjs;
}

async function getOcrText(pdf, onProgress) {
  const pdfjs = await loadPdfJs();
  const { createWorker } = await import("tesseract.js");
  const worker = await createWorker("eng", undefined, {
    logger: ({ status, progress }) => {
      const percentage =
        typeof progress === "number" ? ` ${Math.round(progress * 100)}%` : "";
      onProgress(`${status}${percentage}`);
    },
  });

  try {
    const pages = [];
    for (let pageNumber = 1; pageNumber <= pdf.numPages; pageNumber += 1) {
      onProgress(`Scanning page ${pageNumber} of ${pdf.numPages}...`);
      const page = await pdf.getPage(pageNumber);
      const baseViewport = page.getViewport({ scale: 1 });
      const scale = Math.min(
        2,
        4000 / Math.max(baseViewport.width, baseViewport.height),
      );
      const viewport = page.getViewport({ scale });
      const canvas = document.createElement("canvas");
      canvas.width = Math.ceil(viewport.width);
      canvas.height = Math.ceil(viewport.height);
      const context = canvas.getContext("2d");
      if (!context) throw new Error("Unable to prepare PDF page for scanning.");

      await page.render({ canvasContext: context, viewport }).promise;
      const result = await worker.recognize(canvas);
      pages.push(result.data.text);
      canvas.width = 0;
      canvas.height = 0;
    }
    return pages.join("\n");
  } finally {
    await worker.terminate();
  }
}

export async function extractUserFieldsFromPdf(file, onProgress = () => {}) {
  if (
    !file ||
    (file.type !== "application/pdf" &&
      !file.name.toLowerCase().endsWith(".pdf"))
  ) {
    throw new Error("Choose a PDF file to import.");
  }
  if (file.size > 15 * 1024 * 1024) {
    throw new Error("PDF must be 15 MB or smaller.");
  }

  onProgress("Reading PDF...");
  const pdfjs = await loadPdfJs();
  const loadingTask = pdfjs.getDocument({
    data: await file.arrayBuffer(),
  });
  const pdf = await loadingTask.promise;

  try {
    if (pdf.numPages > 5) {
      throw new Error("PDF must have 5 pages or fewer.");
    }

    const text = await getPdfText(pdf);
    let fields = parseUserFields(text);

    if (Object.keys(fields).length < 4) {
      onProgress("Scanned PDF detected. Running on-device OCR...");
      fields = parseUserFields(await getOcrText(pdf, onProgress));
    }

    if (!Object.keys(fields).length) {
      throw new Error("No customer details were detected. Try a clearer PDF.");
    }

    return fields;
  } finally {
    await loadingTask.destroy();
  }
}
