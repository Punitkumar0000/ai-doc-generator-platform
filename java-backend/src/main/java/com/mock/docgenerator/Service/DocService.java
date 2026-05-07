package com.mock.docgenerator.Service;

import com.mock.docgenerator.Model.CodeRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import org.eclipse.jgit.api.Git;

import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;


@Service
public class DocService {

    public String generateDocs(CodeRequest request) {

        String url = "http://127.0.0.1:8000/generate-docs";

        RestTemplate restTemplate = new RestTemplate();

        Object response = restTemplate.postForObject(url, request, Object.class);

        return response.toString();
    }

    public String processFile(MultipartFile file, String language) {
        try {
            String content = new String(file.getBytes());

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
            RestTemplate restTemplate = new RestTemplate();

            // Convert GitHub URL → raw file URL
            String rawUrl = url
                    .replace("github.com", "raw.githubusercontent.com")
                    .replace("/blob/", "/");

            String code = restTemplate.getForObject(rawUrl, String.class);

            CodeRequest request = new CodeRequest();
            request.setCode(code);
            request.setLanguage(language);

            return generateDocs(request);

        } catch (Exception e) {
            return "Error fetching GitHub file: " + e.getMessage();
        }
    }

    public String processRepository(String repoUrl, String language) {

        try {

            File repoDir = new File("temp-repo");

            // delete old repo if exists
            if (repoDir.exists()) {
                deleteDirectory(repoDir);
            }

            // clone repository
            Git.cloneRepository()
                    .setURI(repoUrl)
                    .setDirectory(repoDir)
                    .call();

            // read all java files
            String combinedCode = Files.walk(repoDir.toPath())
                    .filter(path -> path.toString().endsWith(".java"))
                    .map(this::readFileContent)
                    .collect(Collectors.joining("\n"));

            CodeRequest request = new CodeRequest();
            request.setCode(combinedCode);
            request.setLanguage(language);

            return generateDocs(request);

        } catch (Exception e) {
            return "Error processing repository: " + e.getMessage();
        }
    }

    private String readFileContent(Path path) {
        try {
            return Files.readString(path);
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
