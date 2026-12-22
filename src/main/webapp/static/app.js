// Asks for confirmation before submitting forms marked with data-confirm (deletions).
// Kept in a file because the Content-Security-Policy forbids inline scripts.
document.addEventListener("submit", (event) => {
    const form = event.target;
    const question = form.getAttribute("data-confirm");
    if (question && !window.confirm(question)) {
        event.preventDefault();
    }
});

const sidebarToggle = document.querySelector(".sidebar-toggle");
const sidebarScrim = document.querySelector(".sidebar-scrim");
const sidebar = document.querySelector(".sidebar");

if (sidebarToggle && sidebarScrim && sidebar) {
    const setSidebarOpen = (open) => {
        document.body.classList.toggle("sidebar-open", open);
        sidebarToggle.setAttribute("aria-expanded", String(open));
        sidebarToggle.setAttribute("aria-label", open ? "Close navigation" : "Open navigation");
        sidebarScrim.tabIndex = open ? 0 : -1;
    };

    sidebarToggle.addEventListener("click", () => {
        setSidebarOpen(!document.body.classList.contains("sidebar-open"));
    });
    sidebarScrim.addEventListener("click", () => setSidebarOpen(false));
    sidebar.querySelectorAll("a").forEach((link) => {
        link.addEventListener("click", () => setSidebarOpen(false));
    });
    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape" && document.body.classList.contains("sidebar-open")) {
            setSidebarOpen(false);
            sidebarToggle.focus();
        }
    });
}

document.querySelectorAll("[data-ai-triage]").forEach((button) => {
    button.addEventListener("click", async () => {
        const result = document.querySelector("[data-ai-result]");
        const error = result.querySelector("[data-ai-error]");
        const content = result.querySelector("[data-ai-content]");
        const summary = result.querySelector("[data-ai-summary]");
        const steps = result.querySelector("[data-ai-steps]");
        const originalLabel = button.textContent;

        result.hidden = false;
        error.hidden = true;
        content.hidden = true;
        error.textContent = "";
        button.disabled = true;
        button.textContent = "Generating triage…";

        try {
            const response = await fetch(button.dataset.endpoint, {
                method: "POST",
                credentials: "same-origin",
                headers: { "X-CSRF-Token": button.dataset.csrfToken },
            });
            const data = await response.json();
            if (!response.ok) {
                throw new Error(data.error || "Could not generate incident triage.");
            }
            if (typeof data.summary !== "string" || !Array.isArray(data.investigationSteps)) {
                throw new Error("Ollama returned an invalid triage response.");
            }
            summary.textContent = data.summary;
            steps.replaceChildren(
                ...data.investigationSteps.map((step) => {
                    const item = document.createElement("li");
                    item.textContent = step;
                    return item;
                }),
            );
            content.hidden = false;
        } catch (requestError) {
            error.textContent = requestError.message;
            error.hidden = false;
        } finally {
            button.disabled = false;
            button.textContent = originalLabel;
        }
    });
});
