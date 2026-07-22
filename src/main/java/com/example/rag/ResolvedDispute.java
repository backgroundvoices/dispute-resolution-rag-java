package com.example.rag;

import java.util.List;

/**
 * A grounded resolution: the model's answer plus the policy sources it was given.
 * Returning the sources makes the answer auditable — you can check the citation
 * against the actual retrieved excerpts.
 */
public record ResolvedDispute(String answer, List<String> sources) {
}
