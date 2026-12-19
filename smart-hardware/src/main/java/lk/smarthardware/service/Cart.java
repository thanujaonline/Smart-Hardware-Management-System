package lk.smarthardware.service;
import lombok.Getter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;
import java.math.BigDecimal;
import java.util.*;
@Component @SessionScope @Getter
public class Cart {
    private final Map<Long, BigDecimal> items = new LinkedHashMap<>();   // productId -> quantity (fractions allowed)
}
