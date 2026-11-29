package com.insider.referral;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/** Keeps /api/openapi.yaml (the source for the generated Angular + Dart clients) well-formed. */
class ApiSpecTest {
    private static final Path SPEC = Path.of("..", "api", "openapi.yaml");

    @Test
    @SuppressWarnings("unchecked")
    void everyRefResolvesAndOperationIdsAreUnique() throws Exception {
        Map<String, Object> root;
        try (InputStream in = Files.newInputStream(SPEC)) {
            root = new Yaml().load(in);
        }
        assertThat(root.get("openapi")).isEqualTo("3.0.3");

        List<String> refs = new ArrayList<>();
        List<String> operationIds = new ArrayList<>();
        walk(root, refs, operationIds);

        for (String ref : refs) {
            assertThat(ref).startsWith("#/");
            Object node = root;
            for (String part : ref.substring(2).split("/")) {
                assertThat(node).as("ref %s", ref).isInstanceOf(Map.class);
                node = ((Map<String, Object>) node).get(part);
            }
            assertThat(node).as("unresolved $ref %s", ref).isNotNull();
        }
        Set<String> unique = new HashSet<>(operationIds);
        assertThat(unique).hasSameSizeAs(operationIds);
        assertThat(operationIds).contains("createRequest", "acceptRequest", "clearOffer", "listOffers", "adminApproveVerification");
    }

    @SuppressWarnings("unchecked")
    private static void walk(Object node, List<String> refs, List<String> ops) {
        if (node instanceof Map<?, ?> m) {
            m.forEach((k, v) -> {
                if ("$ref".equals(k)) refs.add((String) v);
                if ("operationId".equals(k)) ops.add((String) v);
                walk(v, refs, ops);
            });
        } else if (node instanceof List<?> l) {
            l.forEach(x -> walk(x, refs, ops));
        }
    }
}
