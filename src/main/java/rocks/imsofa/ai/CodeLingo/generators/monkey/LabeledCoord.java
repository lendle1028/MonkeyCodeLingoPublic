package rocks.imsofa.ai.CodeLingo.generators.monkey;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class LabeledCoord {
    private String label=null;
    private List<Point> points=new ArrayList<>();

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return "LabeledCoord{" +
                "label='" + label + '\'' +
                ", points=" + points +
                '}';
    }

    public List<Point> getPoints() {
        return points;
    }

    public static class Point{
        private Integer x;
        private Integer y;

        public Point(Integer x, Integer y) {
            this.x = x;
            this.y = y;
        }

        public Integer getX() {
            return x;
        }

        public void setX(Integer x) {
            this.x = x;
        }

        public Integer getY() {
            return y;
        }

        public void setY(Integer y) {
            this.y = y;
        }

        public Map<String, Double> toMap(){
            return Map.of("x", Double.valueOf(x), "y", Double.valueOf(y));
        }

        @Override
        public String toString() {
            return "Point{" +
                    "x=" + x +
                    ", y=" + y +
                    '}';
        }
    }
}
