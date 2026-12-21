import { request } from "./collaboration.js";

const byId = (id) => document.getElementById(id);

export function initExplainer(selectedIds) {
  const form = byId("explainForm");
  const question = byId("explainQuestion");
  const submit = byId("explainSubmit");
  const output = byId("explainOutput");

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const objectIds = selectedIds();
    submit.disabled = true;
    output.hidden = false;
    output.dataset.state = "loading";
    output.textContent = "Thinking…";

    try {
      const result = await request("/explain", "POST", {
        scope: objectIds.length ? "selection" : "board",
        objectIds,
        question: question.value,
      });
      output.dataset.state = "success";
      output.textContent = result.explanation;
    } catch (error) {
      output.dataset.state = "error";
      output.textContent = error.message || "The explanation could not be generated.";
    } finally {
      submit.disabled = false;
    }
  });
}
