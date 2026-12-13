package rocks.imsofa.ai.CodeLingo.entities;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

public class Question {
    @JsonProperty(required = true)
    private String text;
    @JsonProperty(required = true)
    private String formattedText;
    @JsonProperty(required = true)
    private String topic;
    @JsonProperty(required = true)
    private int level;
    @JsonProperty(required = true)
    private long score;
    @JsonProperty(required = true)
    private List<String> answers=new ArrayList<>();
    @JsonProperty(required = true)
    private List<List<String>> options=new ArrayList<>();
    @JsonProperty(required = false)
    private String additional=null;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public long getScore() {
        return score;
    }

    public void setScore(long score) {
        this.score = score;
    }

    public List<String> getAnswers() {
        return answers;
    }

    public void setAnswers(List<String> answers) {
        this.answers = answers;
    }

    public String getFormattedText() {
        return formattedText;
    }

    public void setFormattedText(String formattedText) {
        this.formattedText = formattedText;
    }

    public List<List<String>> getOptions() {
        return options;
    }

    public void setOptions(List<List<String>> options) {
        this.options = options;
    }

    public String getAdditional() {
        return additional;
    }

    public void setAdditional(String additional) {
        this.additional = additional;
    }
}
