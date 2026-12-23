package booking.gui;

import booking.BookingServerApp;
import booking.service.BookingService;
import javafx.application.Application;
import javafx.stage.Stage;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

public class BookingFxApp extends Application {
    private ConfigurableApplicationContext spring;
    private MainWindow window;

    @Override
    public void init() {
        String[] args = getParameters().getRaw().toArray(new String[0]);
        spring = new SpringApplicationBuilder(BookingServerApp.class).headless(false).run(args);
    }

    @Override
    public void start(Stage stage) {
        window = new MainWindow(spring.getBean(BookingService.class), stage);
        window.show();
    }

    @Override
    public void stop() {
        if (window != null) window.dispose();
        spring.close();
    }
}
