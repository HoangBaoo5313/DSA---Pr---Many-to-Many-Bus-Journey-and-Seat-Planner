
package src.com.busplanner.generator.gui;

// import src.com.busplanner.GUI.GuiData.*;
import src.com.busplanner.generator.gui.model.*;

import java.util.List;
import java.util.Set;

public class AppState implements MainWindow.Controller {

    public record ScenarioData(
        MapData map,
        List<Request> requests
    ) {}


    public record PlanData(
        List<Booking> bookings,
        List<SeatRow> seats
    ) {}


    public record DispatchData(
        MapData map,
        List<Request> requests,
        PlanData plan,
        EventResult event,
        Set<Integer> rebookedIds
    ) {}

    public interface Core {

        ScenarioData generate(Options options);

        PlanData run(String planner);

        List<Comparison> compare();

        DispatchData apply(EventInput input);
    }


    private final MainWindow window;

    private final Core core;


   
    private Options loadedOptions;



    private boolean hasPlan;


    public AppState(MainWindow window, Core core) {

        this.window = window;
        this.core = core;
    }


    private Core requireCore() {

        if (core == null) {

            throw new IllegalStateException(
                    "Chưa kết nối Core. "
                    + "Hãy chọn Demo thủ công để chạy thử."
            );
        }

        return core;
    }


    private void requireScenario() {

        if (loadedOptions == null) {

            throw new IllegalStateException(
                    "Hãy sinh thành phố trước."
            );
        }
    }


    @Override
    public void generate(Options options) {


        ScenarioData result =
                requireCore().generate(options);

        
        loadedOptions = options;

        hasPlan = false;


        window.showScenario(
                result.map(),
                result.pending()
        );
    }


    @Override
    public void run(Options options) {

        Core c = requireCore();

        requireScenario();


    
        PlanData result = c.run(options.planner());

        hasPlan = true;



        window.showResults(
                result.journeys(),
                result.seats()
        );
    }


    @Override
    public void reload(Options options) {

        requireCore();

        requireScenario();


        // Sinh lại với cấu hình ban đầu
        generate(loadedOptions);
    }


    @Override
    public void compare(Options options) {

        Core c = requireCore();

        requireScenario();

        List<Comparison> result = c.compare();

        window.showComparison(result);
    }


    @Override
    public void event(EventInput input) {

        Core c = requireCore();

        requireScenario();


        if (!hasPlan) {

            throw new IllegalStateException(
                    "Hãy chạy mô phỏng "
                    + "trước khi áp dụng sự kiện."
            );
        }


        DispatchData result = c.apply(input);


        window.showResults(
                result.plan().journeys(),
                result.plan().seats()
        );


        window.showEventResult(result.event());
    }
}
