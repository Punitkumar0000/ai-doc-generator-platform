package com.mock.docgenerator.Service;

import com.mock.docgenerator.Model.CodeRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import org.eclipse.jgit.api.Git;

import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;


@Service
public class DocService {

    private static final Map<String, List<String>> LANGUAGE_EXTENSIONS = Map.ofEntries(
            Map.entry("java", List.of(".java")),
            Map.entry("javascript", List.of(".js", ".jsx", ".mjs", ".cjs")),
            Map.entry("typescript", List.of(".ts", ".tsx")),
            Map.entry("python", List.of(".py")),
            Map.entry("kotlin", List.of(".kt", ".kts")),
            Map.entry("go", List.of(".go")),
            Map.entry("csharp", List.of(".cs")),
            Map.entry("c#", List.of(".cs")),
            Map.entry("cpp", List.of(".cpp", ".cc", ".cxx", ".hpp", ".hh", ".hxx", ".h")),
            Map.entry("c++", List.of(".cpp", ".cc", ".cxx", ".hpp", ".hh", ".hxx", ".h")),
            Map.entry("c", List.of(".c", ".h")),
            Map.entry("ruby", List.of(".rb")),
            Map.entry("php", List.of(".php")),
            Map.entry("swift", List.of(".swift")),
            Map.entry("rust", List.of(".rs")),
            Map.entry("scala", List.of(".scala", ".sc"))
    );

    private final RestTemplate restTemplate;
    private final String aiServiceUrl;

    public DocService(RestTemplate restTemplate,
                      @Value("${ai.service.url:http://127.0.0.1:8000/generate-docs}") String aiServiceUrl) {
        this.restTemplate = restTemplate;
        this.aiServiceUrl = aiServiceUrl;
    }

    public String generateDocs(CodeRequest request) {

        try {
            Object response = restTemplate.postForObject(aiServiceUrl, request, Object.class);

            return response.toString();
        } catch (RestClientException e) {
            return "Error calling AI service: " + e.getMessage();
        }
    }

    public String processFile(MultipartFile file, String language) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);

            CodeRequest request = new CodeRequest();
            request.setCode(content);
            request.setLanguage(language);

            return generateDocs(request);

        } catch (Exception e) {
            return "Error processing file: " + e.getMessage();
        }
    }

    public String processGithub(String url, String language) {

        try {
            String rawUrl = toRawGithubUrl(url);

            String code = restTemplate.getForObject(rawUrl, String.class);
            if (code == null || code.isBlank()) {
                return "No code content found at GitHub URL.";
            }

            CodeRequest request = new CodeRequest();
            request.setCode(code);
            request.setLanguage(language);

            return generateDocs(request);

        } catch (Exception e) {
            return "Error fetching GitHub file: " + e.getMessage();
        }
    }

    private String toRawGithubUrl(String url) {
        String trimmed = url == null ? "" : url.trim();

        if (trimmed.contains("raw.githubusercontent.com")) {
            return trimmed;
        }

        if (!trimmed.contains("github.com") || !trimmed.contains("/blob/")) {
            throw new IllegalArgumentException("Use a GitHub file URL like https://github.com/user/repo/blob/branch/path/File.java");
        }

        return trimmed
                .replace("github.com", "raw.githubusercontent.com")
                .replace("/blob/", "/");
    }

    public String processRepository(String repoUrl, String language) {

        Path repoDir = null;
        try {

            repoDir = Files.createTempDirectory("doc-generator-repo-");

            // clone repository
            Git.cloneRepository()
                    .setURI(repoUrl)
                    .setDirectory(repoDir.toFile())
                    .call();

            List<String> extensions = extensionsFor(language);
            String combinedCode;
            try (Stream<Path> paths = Files.walk(repoDir)) {
                combinedCode = paths
                        .filter(Files::isRegularFile)
                        .filter(path -> hasSupportedExtension(path, extensions))
                        .map(this::readFileWithHeader)
                        .collect(Collectors.joining("\n\n"));
            }

            if (combinedCode.isBlank()) {
                return "No " + language + " files found in repository.";
            }

            CodeRequest request = new CodeRequest();
            request.setCode(combinedCode);
            request.setLanguage(language);

            return generateDocs(request);

        } catch (Exception e) {
            return "Error processing repository: " + e.getMessage();
        } finally {
            if (repoDir != null) {
                deleteDirectory(repoDir.toFile());
            }
        }
    }

    private List<String> extensionsFor(String language) {
        String normalized = language == null ? "" : language.trim().toLowerCase(Locale.ROOT);
        return LANGUAGE_EXTENSIONS.getOrDefault(normalized, List.of("." + normalized));
    }

    private boolean hasSupportedExtension(Path path, List<String> extensions) {
        String fileName = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return extensions.stream().anyMatch(fileName::endsWith);
    }

    private String readFileWithHeader(Path path) {
        try {
            return "// File: " + path + "\n" + Files.readString(path);
        } catch (Exception e) {
            return "";
        }
    }

    private void deleteDirectory(File directory) {

        File[] files = directory.listFiles();

        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }

        directory.delete();
    }
}
