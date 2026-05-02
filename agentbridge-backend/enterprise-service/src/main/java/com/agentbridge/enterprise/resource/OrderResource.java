package com.agentbridge.enterprise.resource;

import com.agentbridge.enterprise.dto.CreateOrderRequest;
import com.agentbridge.enterprise.entity.Order;
import com.agentbridge.enterprise.entity.OrderStatus;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Orders")
@ApplicationScoped
public class OrderResource {

    @GET
    @Operation(summary = "List all orders", description = "Use this endpoint to retrieve all orders")
    public List<Order> listOrders() {
        return Order.listAll();
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Get order by ID")
    public Response getOrder(@PathParam("id") Long id) {
        Order order = Order.findById(id);
        if (order == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(order).build();
    }

    @POST
    @Transactional
    @Operation(summary = "Create a new order")
    public Response createOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setCustomerName(request.getCustomerName());
        order.setItem(request.getItem());
        order.setQuantity(request.getQuantity());
        order.setPrice(request.getPrice());
        order.setStatus(OrderStatus.NEW);
        order.persist();
        
        return Response.status(Response.Status.CREATED).entity(order).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    @Operation(summary = "Delete an order")
    public Response deleteOrder(@PathParam("id") Long id) {
        Order order = Order.findById(id);
        if (order == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        order.delete();
        return Response.status(Response.Status.NO_CONTENT).build();
    }
}

// Made with Bob
