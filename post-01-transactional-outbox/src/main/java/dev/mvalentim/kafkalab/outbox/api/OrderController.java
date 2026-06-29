package dev.mvalentim.kafkalab.outbox.api;

import dev.mvalentim.kafkalab.outbox.domain.Order;
import dev.mvalentim.kafkalab.outbox.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService){
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<Order> create(@RequestBody CreateOrderRequest request,
                                        @RequestParam(defaultValue = "false") boolean simulateFailure){
        var orderSaved = orderService.placerOrder(request.customerId(), request.totalAmount(), simulateFailure);
        return ResponseEntity.ok(orderSaved);
    }
}
