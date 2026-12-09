function element(id) {
    return document.getElementById(id);
}

let step = 0;
let busy = false;
let lineCount = 0;
let originalMessage = "";

const headings = [
    "Generate Bob’s keys",

    "Alice is ready to encrypt",

    "The message is locked",

    "Bob has received the ciphertext",

    "The original message is back"
];

const guidance = [
    "Start with the example numbers below.",

    "Try H first to follow one byte through the calculations.",

    "Send the encrypted numbers. Eva will intercept a copy.",

    "Use Bob’s private key to recover Alice’s message.",

    "Compare the two messages, or try another one."
];

const actionNames = {
    keys: "BOB GENERATES KEYS",

    encrypt: "ALICE ENCRYPTS",

    send: "EVA INTERCEPTS · BOB RECEIVES",

    decrypt: "BOB DECRYPTS"
};

function updateScreen() {

    const bytes = new TextEncoder().encode(
        element("message").value
    ).length;

    const invalidMessage =
        !element("message").value.trim() || bytes > 512;

    element("instruction").textContent = headings[step];

    element("guidance").textContent = guidance[step];

    element("byte-count").textContent =
        bytes + " / 512 UTF-8 bytes";

    element("generate").disabled = busy;

    element("encrypt").disabled =
        busy || step !== 1 || invalidMessage;

    element("send").disabled = busy || step !== 2;

    element("decrypt").disabled = busy || step !== 3;

    element("new-message").disabled = busy || step === 0;

    element("clear-terminal").disabled = busy;

    element("message").readOnly = busy || step >= 2;

    for (const id of ["p", "q", "e"]) {
        element(id).disabled = busy;
    }

    const items = document.querySelectorAll(".steps li");

    for (let i = 0; i < items.length; i++) {

        items[i].classList.toggle("done", i < step);

        items[i].classList.toggle("current", i === step);

        items[i].setAttribute(
            "aria-current",
            i === step ? "step" : "false"
        );
    }

    element("alice-status").textContent =
        step >= 2 ? "Encrypted"
            : step === 1 ? "Ready"
                : "Waiting";

    element("eva-status").textContent =
        step >= 3 ? "Intercepted" : "Watching";

    element("bob-status").textContent =
        step === 4 ? "Unlocked"
            : step === 3 ? "Received"
                : step >= 1 ? "Keys ready"
                    : "Waiting";
}

function output(id, text, empty = false) {

    element(id).textContent = text;

    element(id).classList.toggle("empty", empty);
}

function resetMessage() {

    output(
        "cipher",
        "Your encrypted numbers appear here.",
        true
    );

    output(
        "intercepted",
        "Waiting for Alice to send.",
        true
    );

    output(
        "received",
        "Waiting for Alice to send.",
        true
    );

    output(
        "recovered",
        "Bob’s original text appears here.",
        true
    );

    element("match").hidden = true;

    element("route").classList.remove("moving");
}

async function api(action, values = {}) {

    const response = await fetch("/api/" + action, {
        method: "POST",
        body: new URLSearchParams(values)
    });

    const text = await response.text();

    if (!response.ok) {
        throw new Error(text);
    }

    return text;
}

function showResult(action, text) {

    if (action === "keys") {

        const values = text.trim().split(/\s+/);

        const names = ["p", "q", "n", "phi", "e", "d"];

        for (let i = 0; i < names.length; i++) {

            element("value-" + names[i]).textContent =
                values[i];
        }

        const publicKey =
            "e = " + values[4] + " · n = " + values[2];

        element("alice-key").textContent = publicKey;

        element("eva-key").textContent = publicKey;

        element("bob-key").textContent =
            "d = " + values[5] + " · n = " + values[2];

        clearTerminal();

        resetMessage();

        step = 1;
    }

    if (action === "encrypt") {

        originalMessage = element("message").value;

        output("cipher", text);

        step = 2;
    }

    if (action === "send") {

        output("intercepted", text);

        output("received", text);

        element("route").classList.add("moving");

        step = 3;
    }

    if (action === "decrypt") {

        output("recovered", text);

        element("match").textContent =
            text === originalMessage
                ? "✓ Matches Alice’s original message"
                : "The recovered message differs from the original.";

        element("match").hidden = false;

        step = 4;
    }
}

function clearTerminal() {

    element("terminal").replaceChildren();

    lineCount = 0;

    element("line-count").textContent = "0 lines";

    element("terminal-status").textContent = "Trace cleared";
}

function showTrace(action, trace) {

    const terminal = element("terminal");

    const placeholder =
        terminal.querySelector(".terminal-empty");

    if (placeholder) {
        placeholder.remove();
    }

    const heading = document.createElement("h3");

    heading.className = "trace-heading";

    heading.textContent = "› " + actionNames[action];

    terminal.append(heading);

    const lines = trace.trimEnd().split("\n");

    for (const text of lines) {

        const row = document.createElement("div");

        const number = document.createElement("span");

        const content = document.createElement("code");

        row.className = "terminal-line";

        number.className = "line-number";

        number.textContent =
            String(++lineCount).padStart(2, "0");

        content.textContent = text;

        content.className = text.trim().endsWith(";")
            ? "trace-code"
            : "trace-result";

        row.append(number, content);

        terminal.append(row);
    }

    element("line-count").textContent =
        lineCount + " lines";

    terminal.scrollTop = terminal.scrollHeight;
}

async function run(action) {

    if (busy) {
        return;
    }

    busy = true;

    element("error").textContent = "";

    element("terminal-status").textContent =
        "Running Java…";

    element("terminal-light").classList.add("running");

    updateScreen();

    let values = {};

    if (action === "keys") {

        values = {
            p: element("p").value,
            q: element("q").value,
            e: element("e").value
        };
    }

    if (action === "encrypt") {

        values = {
            message: element("message").value
        };
    }

    try {

        const text = await api(action, values);

        showResult(action, text);

        const trace = await api("trace");

        showTrace(action, trace);

        element("terminal-status").textContent =
            "Step completed";

    } catch (error) {

        element("error").textContent =
            error instanceof TypeError
                ? "Cannot reach Java. Keep Main running at 127.0.0.1:7080."
                : error.message;

        element("terminal-status").textContent =
            "Step failed";

    } finally {

        busy = false;

        element("terminal-light").classList.remove("running");

        updateScreen();
    }
}

element("generate").onclick = () => run("keys");

element("encrypt").onclick = () => run("encrypt");

element("send").onclick = () => run("send");

element("decrypt").onclick = () => run("decrypt");

element("clear-terminal").onclick = clearTerminal;

element("message").oninput = updateScreen;

element("new-message").onclick = () => {

    resetMessage();

    step = 1;

    element("error").textContent = "";

    updateScreen();

    element("message").focus();
};

updateScreen();