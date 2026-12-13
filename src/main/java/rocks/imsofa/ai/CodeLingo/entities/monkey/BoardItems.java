package rocks.imsofa.ai.CodeLingo.entities.monkey;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BoardItems {
    @JsonProperty(required = true)
    private Map<String, Coord> players=new HashMap<>();
    @JsonProperty(required = true)
    private Coord destination;
    @JsonProperty(required = true)
    private Map<String, List<Coord>> entities=new HashMap<>();
    @JsonProperty(required = true)
    private Map<String, List<Coord>> collectibles=new HashMap<>();

    public Map<String, Coord> getPlayers() {
        return players;
    }

    public void setPlayers(Map<String, Coord> players) {
        this.players = players;
    }

    public Coord getDestination() {
        return destination;
    }

    public void setDestination(Coord destination) {
        this.destination = destination;
    }

    public Map<String, List<Coord>> getEntities() {
        return entities;
    }

    public void setEntities(Map<String, List<Coord>> entities) {
        this.entities = entities;
    }

    public Map<String, List<Coord>> getCollectibles() {
        return collectibles;
    }

    public void setCollectibles(Map<String, List<Coord>> collectibles) {
        this.collectibles = collectibles;
    }
}
