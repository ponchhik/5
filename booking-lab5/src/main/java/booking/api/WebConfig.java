package booking.api;

import booking.dto.BookingType;
import booking.dto.ImportMode;
import booking.exchange.ExportFormat;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Превращение строки из URL
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, BookingType.class, BookingType::parse);
        registry.addConverter(String.class, ExportFormat.class, ExportFormat::parse);
        registry.addConverter(String.class, ImportMode.class, ImportMode::parse);
    }
}
