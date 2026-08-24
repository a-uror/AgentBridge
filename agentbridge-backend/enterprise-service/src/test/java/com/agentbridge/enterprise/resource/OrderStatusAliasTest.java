package com.agentbridge.enterprise.resource;

import com.agentbridge.enterprise.entity.OrderStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrderStatusAliasTest {

    @Test
    void pendingAndOpenMapToNew() {
        assertEquals(OrderStatus.NEW, OrderResource.parseOrderStatus("pending"));
        assertEquals(OrderStatus.NEW, OrderResource.parseOrderStatus("OPEN"));
        assertEquals(OrderStatus.NEW, OrderResource.parseOrderStatus("new"));
    }

    @Test
    void canonicalStatusesParse() {
        assertEquals(OrderStatus.PROCESSING, OrderResource.parseOrderStatus("PROCESSING"));
        assertEquals(OrderStatus.SHIPPED, OrderResource.parseOrderStatus("shipped"));
        assertEquals(OrderStatus.CANCELLED, OrderResource.parseOrderStatus("cancelled"));
    }

    @Test
    void deliveredIsNotAStatus() {
        assertNull(OrderResource.parseOrderStatus("DELIVERED"));
    }
}
