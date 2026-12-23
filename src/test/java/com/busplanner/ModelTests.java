package com.busplanner;

import static com.busplanner.AllTests.check;

import com.busplanner.model.Time;

/** Test cho model chung (com.busplanner.model). */
public class ModelTests {
    static void register() {
        AllTests.test("Time.parse(\"08:05\") = 29100 giây và Time.fmt đổi ngược lại", ModelTests::timeRoundTrip);
    }

    static void timeRoundTrip() {
        check(Time.parse("08:05") == 29100, "Time.parse(\"08:05\") = " + Time.parse("08:05"));
        check(Time.parse("00:00") == 0, "Time.parse(\"00:00\") phải bằng 0");
        check(Time.fmt(29100).equals("08:05"), "Time.fmt(29100) = " + Time.fmt(29100));
    }
}
