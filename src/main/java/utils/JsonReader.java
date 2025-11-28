package utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.nio.file.Paths;

public class JsonReader {
    private static JsonNode root;

    static {
        try {
            ObjectMapper mapper = new ObjectMapper();
            File f = Paths.get(System.getProperty("user.dir"), "test-data", "test-data.json").toFile();
            root = mapper.readTree(f);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load test-data.json", e);
        }
    }

    public static JsonNode getRoot() {
        return root;
    }
}
