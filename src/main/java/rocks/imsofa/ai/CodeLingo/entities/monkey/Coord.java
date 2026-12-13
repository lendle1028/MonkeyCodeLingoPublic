package rocks.imsofa.ai.CodeLingo.entities.monkey;

import com.fasterxml.jackson.annotation.JsonProperty;

public class Coord {
    @JsonProperty(required = true)
    private int x;
    @JsonProperty(required = true)
    private int y;

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }
}
