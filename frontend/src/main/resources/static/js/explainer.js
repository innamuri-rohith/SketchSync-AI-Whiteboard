import { request } from "./collaboration.js";

const byId = (id) => document.getElementById(id);

export function initExplainer(selectedIds, createBoardImage, addWrittenNote) {
  const form = byId("explainForm");
  const question = byId("explainQuestion");
  const submit = byId("explainSubmit");
  const writeTopic = byId("writeTopic");
  const addToBoard = byId("addToBoard");
  const output = byId("explainOutput");
  const editable = byId("workspace").dataset.editable === "true";
  let preview = null;
  writeTopic.disabled = !editable;

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    preview = null;
    addToBoard.hidden = true;
    const objectIds = selectedIds();
    submit.disabled = true;
    writeTopic.disabled = true;
    output.hidden = false;
    output.dataset.state = "loading";
    output.textContent = "Thinking…";

    try {
      const boardImage = await createBoardImage(objectIds);
      const result = await request("/explain", "POST", {
        scope: objectIds.length ? "selection" : "board",
        objectIds,
        question: question.value,
        boardImage,
      });
      output.dataset.state = "success";
      output.textContent = result.explanation;
    } catch (error) {
      output.dataset.state = "error";
      output.textContent = error.message || "The explanation could not be generated.";
    } finally {
      submit.disabled = false;
      writeTopic.disabled = !editable;
    }
  });

  writeTopic.addEventListener("click", async () => {
    const topic = question.value.trim();
    if (!topic) {
      output.hidden = false;
      output.dataset.state = "error";
      output.textContent = "Enter a topic to explain and add to the board.";
      return;
    }
    if (topic.length > 300) {
      output.hidden = false;
      output.dataset.state = "error";
      output.textContent = "Keep the topic under 300 characters.";
      return;
    }

    preview = null;
    addToBoard.hidden = true;
    submit.disabled = true;
    writeTopic.disabled = true;
    output.hidden = false;
    output.dataset.state = "loading";
    output.textContent = "Writing an explanation…";

    try {
      const result = await request("/write", "POST", { topic });
      preview = { topic, explanation: result.explanation };
      output.dataset.state = "success";
      output.textContent = result.explanation;
      addToBoard.hidden = false;
    } catch (error) {
      output.dataset.state = "error";
      output.textContent = error.message || "The topic explanation could not be generated.";
    } finally {
      submit.disabled = false;
      writeTopic.disabled = !editable;
    }
  });

  addToBoard.addEventListener("click", () => {
    if (!preview) return;
    try {
      addWrittenNote(preview.topic, preview.explanation);
      preview = null;
      addToBoard.hidden = true;
      output.dataset.state = "success";
      output.textContent = "Added to the board; saving for collaborators…";
    } catch (error) {
      output.dataset.state = "error";
      output.textContent = error.message || "The explanation could not be added to the board.";
    }
  });
}
