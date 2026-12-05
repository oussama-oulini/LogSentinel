// Asks for confirmation before submitting forms marked with data-confirm (deletions).
// Kept in a file because the Content-Security-Policy forbids inline scripts.
document.addEventListener("submit", (event) => {
    const form = event.target;
    const question = form.getAttribute("data-confirm");
    if (question && !window.confirm(question)) {
        event.preventDefault();
    }
});
