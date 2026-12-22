package src.com.busplanner.io;
import src.com.busplanner.generator.gui.model.Network;
import src.com.busplanner.generator.gui.model.Request;
import src.com.busplanner.generator.gui.model.sim.Event;

import java.util.ArrayList;
import java.util.List;

public class Scenario {
    public final String name;
    public final Network network;
    public final List<Request> requests = new ArrayList<>();
    public final List<Event> events = new ArrayList<>();

    public Scenario(String name, Network network) {
        this.name = name;
        this.network = network;
    }
}