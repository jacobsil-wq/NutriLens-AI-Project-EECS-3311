package ca.yorku.nutrilens.external;

import ca.yorku.nutrilens.model.ResearchCitation;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PubMedEvidenceAdapterTests {

    @Test
    void readsSearchIdentifiers() throws Exception {
        String json = """
            {"esearchresult":{"count":"2","idlist":["12345","67890"]}}
            """;
        assertEquals(List.of("12345", "67890"),
                PubMedEvidenceAdapter.parseIds(json));
    }

    @Test
    void readsCitationsWithRealPubMedLinks() throws Exception {
        String json = """
            {"result":{"uids":["12345"],
              "12345":{"uid":"12345", "title":"Example article title",
                "fulljournalname":"Sample Food Journal", "pubdate":"2024 Jan"}}}
            """;
        List<ResearchCitation> citations = PubMedEvidenceAdapter.parseCitations(
                json, List.of("12345"));
        assertEquals(1, citations.size());
        assertEquals("Example article title", citations.get(0).title());
        assertEquals("Sample Food Journal", citations.get(0).journal());
        assertEquals("2024 Jan", citations.get(0).publicationDate());
        assertEquals("https://pubmed.ncbi.nlm.nih.gov/12345/", citations.get(0).url());
    }

    @Test
    void ignoresUnlistedAndIncompleteResults() throws Exception {
        String json = """
            {"result":{"uids":["99999"],
              "99999":{"title":"Unrelated"},
              "12345":{"title":""}}}
            """;
        assertTrue(PubMedEvidenceAdapter.parseCitations(json,
                List.of("12345", "67890")).isEmpty());
    }

    @Test
    void rejectsInvalidResponsesAndQueriesWithoutNetwork() {
        assertThrows(IOException.class, () ->
                PubMedEvidenceAdapter.parseIds("{\"error\":\"invalid\"}"));
        assertThrows(IOException.class, () ->
                PubMedEvidenceAdapter.parseCitations("{}", List.of("123")));

        PubMedEvidenceAdapter adapter = new PubMedEvidenceAdapter(
                HttpClient.newHttpClient(), URI.create("http://127.0.0.1:9/"));
        assertThrows(IllegalArgumentException.class, () -> adapter.search("", 5));
        assertThrows(IllegalArgumentException.class, () -> adapter.search("citric acid", 6));
        assertThrows(IllegalArgumentException.class, () -> adapter.search("citric acid\nunsafe", 5));
    }
}
