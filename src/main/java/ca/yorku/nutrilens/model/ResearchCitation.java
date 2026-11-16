package ca.yorku.nutrilens.model;

/** PubMed article metadata. A search result is not a scientific conclusion. */
public record ResearchCitation(
        String pmid,
        String title,
        String journal,
        String publicationDate,
        String url
) { }
