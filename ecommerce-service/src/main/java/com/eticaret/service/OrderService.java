package com.eticaret.service;

import com.eticaret.domain.Customer;
import com.eticaret.domain.Order;
import com.eticaret.domain.OrderItem;
import com.eticaret.domain.Product;
import com.eticaret.dto.CreateOrderRequest;
import com.eticaret.dto.OrderItemRequest;
import com.eticaret.dto.OrderResponse;
import com.eticaret.exception.InvalidOrderStateException;
import com.eticaret.exception.PaymentFailedException;
import com.eticaret.exception.ResourceNotFoundException;
import com.eticaret.pattern.observer.OrderEvent;
import com.eticaret.pattern.observer.OrderEventPublisher;
import com.eticaret.pattern.observer.OrderEventType;
import com.eticaret.pattern.payment.PaymentMethod;
import com.eticaret.pattern.payment.PaymentResult;
import com.eticaret.pattern.payment.PaymentStrategy;
import com.eticaret.pattern.payment.PaymentStrategyFactory;
import com.eticaret.repository.CustomerRepository;
import com.eticaret.repository.OrderRepository;
import com.eticaret.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Consumer;

/**
 * Sipariş iş akışını yönetir. Desenlerin bir araya geldiği yer burasıdır:
 *  - Repository : veriye erişim
 *  - Factory    : ödeme yöntemine göre strateji seçimi
 *  - Strategy   : ödemenin kendisi
 *  - State      : geçiş kuralları (Order -> OrderState)
 *  - Observer   : stok iadesi, bildirim, fatura gibi yan etkiler
 */
@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final PaymentStrategyFactory paymentStrategyFactory;
    private final OrderEventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository,
                        CustomerRepository customerRepository,
                        ProductRepository productRepository,
                        PaymentStrategyFactory paymentStrategyFactory,
                        OrderEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.paymentStrategyFactory = paymentStrategyFactory;
        this.eventPublisher = eventPublisher;
    }

    public OrderResponse createOrder(CreateOrderRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Müşteri", request.customerId()));

        Order order = new Order(customer);
        for (OrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Ürün", itemRequest.productId()));
            product.decreaseStock(itemRequest.quantity()); // stok yetmezse istisna -> transaction geri alınır
            order.addItem(new OrderItem(product, itemRequest.quantity()));
        }
        orderRepository.save(order);
        eventPublisher.publish(new OrderEvent(OrderEventType.CREATED, order));
        return OrderResponse.from(order);
    }

    public OrderResponse payOrder(Long orderId, PaymentMethod method) {
        Order order = find(orderId);
        // Para çekmeden ÖNCE durumun ödemeye uygun olduğunu doğrula (ör. iki kez ödeme engellenir)
        if (!order.canPerform("pay")) {
            throw new InvalidOrderStateException(order.getStatus() + " durumundaki sipariş ödenemez");
        }

        PaymentStrategy strategy = paymentStrategyFactory.create(method);   // Factory
        PaymentResult result = strategy.pay(order.getTotalAmount());         // Strategy
        if (!result.success()) {
            throw new PaymentFailedException(result.message());
        }
        order.pay(method, result.transactionId(), result.amountCharged());   // State
        eventPublisher.publish(new OrderEvent(OrderEventType.PAID, order));  // Observer
        return OrderResponse.from(order);
    }

    public OrderResponse shipOrder(Long orderId) {
        return changeState(orderId, Order::ship, OrderEventType.SHIPPED);
    }

    public OrderResponse deliverOrder(Long orderId) {
        return changeState(orderId, Order::deliver, OrderEventType.DELIVERED);
    }

    public OrderResponse cancelOrder(Long orderId) {
        return changeState(orderId, Order::cancel, OrderEventType.CANCELLED);
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long orderId) {
        return OrderResponse.from(find(orderId));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getByCustomer(Long customerId) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(OrderResponse::from).toList();
    }

    private OrderResponse changeState(Long orderId, Consumer<Order> transition, OrderEventType eventType) {
        Order order = find(orderId);
        transition.accept(order);                                   // geçersizse State istisna fırlatır
        eventPublisher.publish(new OrderEvent(eventType, order));
        return OrderResponse.from(order);
    }

    private Order find(Long id) {
        return orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Sipariş", id));
    }
}
