package rocks.imsofa.ai.CodeLingo.entities;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

public class QuestionVerificationResult {
    @JsonProperty(required = true)
    private List<Boolean> passed=new ArrayList<>();
    @JsonProperty(required = true)
    private List<String> comments=new ArrayList<>();

    public List<Boolean> getPassed() {
        return passed;
    }

    public void setPassed(List<Boolean> passed) {
        this.passed = passed;
    }

    public List<String> getComments() {
        return comments;
    }

    public void setComments(List<String> comments) {
        this.comments = comments;
    }
}
