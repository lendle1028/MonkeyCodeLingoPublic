package rocks.imsofa.ai.CodeLingo.apis;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import rocks.imsofa.ai.CodeLingo.entities.Question;
import rocks.imsofa.ai.CodeLingo.services.QuestionService;

@RestController
public class QuestionAPIController {
    @Autowired
    private QuestionService questionGeneratorService;

    @CrossOrigin(origins = "*")
    @GetMapping("/api/generateQuestion/language/{language}")
    public Question generateQuestion(@PathVariable String language,
                                     @RequestParam("topic") String topic,
                                     @RequestParam("level") int level,
                                     @RequestParam(value = "apiKey", required = false) String apiKey) throws Exception {
        return questionGeneratorService.generateQuestion(language, topic, level);
    }
}
