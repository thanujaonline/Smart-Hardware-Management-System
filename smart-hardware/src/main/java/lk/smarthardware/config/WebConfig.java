package lk.smarthardware.config;
import lk.smarthardware.service.PhotoStorage;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
@Configuration
public class WebConfig implements WebMvcConfigurer {      // serves uploaded product photos at /uploads/**
    private final PhotoStorage photos;
    public WebConfig(PhotoStorage p) { photos = p; }
    @Override public void addResourceHandlers(ResourceHandlerRegistry r) {
        r.addResourceHandler("/uploads/**").addResourceLocations(photos.getDir().toUri().toString());
        r.addResourceHandler("/slips/**").addResourceLocations(photos.getSlipDir().toUri().toString());   // bank slips: logged-in users only
    }
}
