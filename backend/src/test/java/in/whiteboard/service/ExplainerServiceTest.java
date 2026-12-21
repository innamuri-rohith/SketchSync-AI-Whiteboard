package in.whiteboard.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.whiteboard.entity.Board;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ExplainerServiceTest {
    private static final String BOARD_ID = "board-id";

    private BoardService boards;
    private MockRestServiceServer server;
    private ExplainerService explainer;
    private ObjectMapper json;

    @BeforeEach
    void setUp() {
        boards = mock(BoardService.class);
        json = new ObjectMapper();
        RestClient.Builder builder = RestClient.builder().baseUrl("https://openrouter.ai/api/v1");
        server = MockRestServiceServer.bindTo(builder).build();
        explainer = new ExplainerService(boards, builder.build(), json, "test-key", "test/model");
    }

    @Test
    void sendsOnlySelectedServerObjectsWithoutImageData() throws Exception {
        Board board = new Board("Sprint plan");
        board.replaceDrawing("""
                [
                  {"id":"selected","type":"text","text":"Plan: draw safely","color":"#000000","width":2,"opacity":1,"x":1,"y":2,"w":100,"h":40},
                  {"id":"image","type":"image","src":"data:image/png;base64,PRIVATE_IMAGE_BYTES","color":"#000000","width":2,"opacity":1,"x":3,"y":4,"w":20,"h":20}
                ]
                """, "#ffffff");
        when(boards.open(BOARD_ID, "user-id")).thenReturn(board);
        server.expect(requestTo("https://openrouter.ai/api/v1/chat/completions"))
                .andExpect(content().string(allOf(
                        containsString("Plan: draw safely"),
                        containsString("imageContent"),
                        not(containsString("PRIVATE_IMAGE_BYTES")))))
                .andExpect(header("Authorization", equalTo("Bearer test-key")))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"The selected note describes the plan."}}]}
                        """, org.springframework.http.MediaType.APPLICATION_JSON));

        var result = explainer.explain(BOARD_ID, "user-id", json.readTree("""
                {"scope":"selection","objectIds":["selected","image"],"question":"What does this note say?"}
                """));

        assertEquals("The selected note describes the plan.", result.explanation());
        var limited = assertThrows(ResponseStatusException.class, () -> explainer.explain(
                BOARD_ID, "user-id", json.readTree("""
                        {"scope":"selection","objectIds":["selected"]}
                        """)));
        assertEquals(429, limited.getStatusCode().value());
        server.verify();
        verify(boards, times(2)).open(BOARD_ID, "user-id");
    }

    @Test
    void rejectsStaleSelectionWithoutCallingProvider() throws Exception {
        Board board = new Board("Sprint plan");
        board.replaceDrawing("[]", "#ffffff");
        when(boards.open(BOARD_ID, "user-id")).thenReturn(board);

        assertThrows(IllegalArgumentException.class, () -> explainer.explain(
                BOARD_ID, "user-id", json.readTree("""
                        {"scope":"selection","objectIds":["missing"]}
                        """)));
        server.verify();
    }

    @Test
    void requiresBoardMembershipBeforeProviderCall() throws Exception {
        doThrow(new org.springframework.security.access.AccessDeniedException("denied"))
                .when(boards).open(BOARD_ID, "user-id");

        assertThrows(AccessDeniedException.class, () -> explainer.explain(
                BOARD_ID, "user-id", json.readTree("""
                        {"scope":"board","objectIds":[]}
                        """)));
        verify(boards).open(BOARD_ID, "user-id");
        server.verify();
    }

    @Test
    void reportsMissingApiKeyWithoutCallingProvider() throws Exception {
        when(boards.open(BOARD_ID, "user-id")).thenReturn(new Board("Sprint plan"));
        explainer = new ExplainerService(boards, RestClient.create("https://openrouter.ai/api/v1"),
                json, "", "test/model");

        var unavailable = assertThrows(ResponseStatusException.class, () -> explainer.explain(
                BOARD_ID, "user-id", json.readTree("""
                        {"scope":"board","objectIds":[]}
                        """)));

        assertEquals(503, unavailable.getStatusCode().value());
        server.verify();
    }
}
