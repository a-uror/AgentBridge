package com.agentbridge.enterprise.resource;

import com.agentbridge.enterprise.dto.CreateCustomerRequest;
import com.agentbridge.enterprise.entity.Customer;
import com.agentbridge.enterprise.entity.Order;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/customers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Customers")
@ApplicationScoped
public class CustomerResource {

    @GET
    @Operation(operationId = "listCustomers", summary = "List all customers")
    public List<Customer> listCustomers() {
        return Customer.listAll();
    }

    @GET
    @Path("/{id}")
    @Operation(operationId = "getCustomer", summary = "Get customer by ID")
    public Response getCustomer(@PathParam("id") Long id) {
        Customer customer = Customer.findById(id);
        if (customer == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(customer).build();
    }

    @POST
    @Transactional
    @Operation(operationId = "createCustomer", summary = "Create a new customer")
    public Response createCustomer(@Valid CreateCustomerRequest request) {
        // Check for duplicate email
        Customer existing = Customer.find("email", request.getEmail()).firstResult();
        if (existing != null) {
            return Response.status(Response.Status.CONFLICT)
                .entity("{\"error\":\"Customer with email " + request.getEmail() + " already exists\"}")
                .build();
        }
        Customer customer = new Customer();
        customer.setName(request.getName());
        customer.setEmail(request.getEmail());
        customer.persist();
        return Response.status(Response.Status.CREATED).entity(customer).build();
    }

    @PUT
    @Path("/{id}")
    @Transactional
    @Operation(operationId = "updateCustomer", summary = "Update an existing customer")
    public Response updateCustomer(@PathParam("id") Long id, @Valid CreateCustomerRequest updatedCustomer) {
        Customer customer = Customer.findById(id);
        if (customer == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        
        // Check if email is being changed to one that already exists
        if (!customer.getEmail().equals(updatedCustomer.getEmail())) {
            Customer existing = Customer.find("email", updatedCustomer.getEmail()).firstResult();
            if (existing != null && !existing.id.equals(id)) {
                return Response.status(Response.Status.CONFLICT)
                    .entity("{\"error\":\"Email " + updatedCustomer.getEmail() + " is already in use\"}")
                    .build();
            }
        }
        
        customer.setName(updatedCustomer.getName());
        customer.setEmail(updatedCustomer.getEmail());
        customer.persist();
        
        return Response.ok(customer).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    @Operation(operationId = "deleteCustomer", summary = "Delete a customer and all their orders")
    public Response deleteCustomer(@PathParam("id") Long id) {
        Customer customer = Customer.findById(id);
        if (customer == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        
        // Delete all orders for this customer first (cascade delete)
        long deletedOrders = Order.delete("customer.id", id);
        
        // Now delete the customer
        customer.delete();
        
        return Response.ok()
            .entity("{\"message\":\"Customer deleted successfully\",\"deletedOrders\":" + deletedOrders + "}")
            .build();
    }
}

