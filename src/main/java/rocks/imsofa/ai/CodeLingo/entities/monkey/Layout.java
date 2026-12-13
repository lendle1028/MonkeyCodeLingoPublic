package rocks.imsofa.ai.CodeLingo.entities.monkey;

import com.fasterxml.jackson.annotation.JsonProperty;

public class Layout {
    @JsonProperty(required = true)
    private int rows;
    @JsonProperty(required = true)
    private int cols;

    public int getRows() {
        return rows;
    }

    public void setRows(int rows) {
        this.rows = rows;
    }

    public int getCols() {
        return cols;
    }

    public void setCols(int cols) {
        this.cols = cols;
    }
}
