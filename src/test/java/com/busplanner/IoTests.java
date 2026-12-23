package com.busplanner;

import static com.busplanner.AllTests.check;

import com.busplanner.io.Scenario;
import com.busplanner.io.ScenarioIO;
import com.busplanner.model.Time;
import com.busplanner.model.Trip;

import java.nio.file.Paths;

/** Test cho Role 1: đọc file kịch bản (com.busplanner.io). */
public class IoTests {
    static void register() {
        AllTests.test("ScenarioIO đọc đúng scenarios/demo_spec.txt (5 trạm, 2 chuyến, 2 khách, 1 sự kiện)",
                IoTests::loadDemoSpec);
    }

    static void loadDemoSpec() throws Exception {
        Scenario sc = ScenarioIO.load(Paths.get("scenarios", "demo_spec.txt"));
        check(sc.network.stops.size() == 5, "số trạm = " + sc.network.stops.size());
        check(sc.network.trips.size() == 2, "số chuyến = " + sc.network.trips.size());
        check(sc.requests.size() == 2, "số khách = " + sc.requests.size());
        check(sc.events.size() == 1, "số sự kiện = " + sc.events.size());
        check(sc.network.minTransfer == 120, "minTransfer = " + sc.network.minTransfer);

        Trip t1 = sc.network.trips.get(0);
        check(t1.capacity == 1, "T1 phải có 1 ghế");
        check(t1.dep[0] == Time.parse("08:05"), "T1 rời trạm đầu lúc " + Time.fmt(t1.dep[0]));
    }
}
