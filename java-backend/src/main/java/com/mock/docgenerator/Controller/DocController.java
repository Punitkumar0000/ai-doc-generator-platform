package com.mock.docgenerator.Controller;

import com.mock.docgenerator.Model.CodeRequest;
import com.mock.docgenerator.Service.DocService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/docs")
public class DocController {

    @Autowired
    private DocService docService;

    @PostMapping
    public String generate(@RequestBody CodeRequest request) {
        return docService.generateDocs(request);
    }

    @PostMapping("/upload")
    public String uploadFile(@RequestParam("file") MultipartFile file,
                             @RequestParam("language") String language) {
        return docService.processFile(file, language);
    }

    @PostMapping("/github")
    public String fromGithub(@RequestParam("url") String url,
                             @RequestParam("language") String language) {
        return docService.processGithub(url, language);
    }

    @PostMapping("/github-repo")
    public String processRepo(@RequestParam("repoUrl") String repoUrl,
                              @RequestParam("language") String language) {
        return docService.processRepository(repoUrl, language);
    }
}
