package com.eticaret.domain;

import com.eticaret.pattern.payment.PaymentMethod;
import com.eticaret.pattern.state.OrderState;
import com.eticaret.pattern.state.OrderStates;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sipariş. Durum geçişleri (pay/ship/deliver/cancel) STATE desenine devredilir:
 * Order, "şu durumda bu işlem yapılabilir mi?" sorusunu kendisi cevaplamaz,
 * o anki durum nesnesine sorar.
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Customer customer;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;

    private String transactionId;

    @Column(precision = 12, scale = 2)
    private BigDecimal amountCharged;

    private Instant createdAt = Instant.now();

    protected Order() {
    }

    public Order(Customer customer) {
        this.customer = customer;
    }

    public void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
        totalAmount = totalAmount.add(item.lineTotal());
    }

    // ---- STATE deseni: işlemler o anki durum nesnesine devredilir ----

    public OrderState getState() {
        return OrderStates.of(status);
    }

    public boolean canPerform(String action) {
        return getState().allowedActions().contains(action);
    }

    /** Yalnızca durum sınıfları tarafından çağrılır. */
    public void transitionTo(OrderState next) {
        this.status = next.status();
    }

    public void pay(PaymentMethod method, String transactionId, BigDecimal amountCharged) {
        getState().pay(this);
        this.paymentMethod = method;
        this.transactionId = transactionId;
        this.amountCharged = amountCharged;
    }

    public void ship() {
        getState().ship(this);
    }

    public void deliver() {
        getState().deliver(this);
    }

    public void cancel() {
        getState().cancel(this);
    }

    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public List<OrderItem> getItems() { return Collections.unmodifiableList(items); }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getTransactionId() { return transactionId; }
    public BigDecimal getAmountCharged() { return amountCharged; }
    public Instant getCreatedAt() { return createdAt; }
}
