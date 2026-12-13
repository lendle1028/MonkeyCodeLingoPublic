package rocks.imsofa.ai.CodeLingo.entities.monkey;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

public class Board {
    @JsonProperty(required = true)
    private Layout layout;
    @JsonProperty(required = true)
    private BoardItems items;
    @JsonProperty(required = true)
    private List<String> possible_answer=new ArrayList<>();

    public Layout getLayout() {
        return layout;
    }

    public void setLayout(Layout layout) {
        this.layout = layout;
    }

    public BoardItems getItems() {
        return items;
    }

    public void setItems(BoardItems items) {
        this.items = items;
    }

    public static void main(String[] args) throws Exception {
        Gson gson=new Gson();
        String json= """
                {
                "layout": { "rows": 5, "cols": 5 },
                    "items": {
                        "players": {
                            "player_monkey": { "x": 0, "y": 0 }
                        },
                        "destination": { "x": 4, "y": 0 },
                        "collectibles": {
                            "element_wood": [{"x": 3, "y": 0}],
                            "sapphire_mp": [{"x": 1, "y": 0}]
                        },
                        "entities": {
                            "obstacle_shadow": [{"x": 2, "y": 0}]
                        }
                    }
                }
                """;
        Board board=gson.fromJson(json,Board.class);
        System.out.println(board.getItems().getCollectibles());
    }
}
