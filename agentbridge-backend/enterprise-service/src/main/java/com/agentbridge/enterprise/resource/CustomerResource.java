package com.agentbridge.enterprise.resource;

import com.agentbridge.enterprise.entity.Customer;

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

@Path("/customers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Customers")
@ApplicationScoped
public class CustomerResource {

    @GET
    @Operation(summary = "List all customers")
    public List<Customer> listCustomers() {
        return Customer.listAll();
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Get customer by ID")
    public Response getCustomer(@PathParam("id") Long id) {
        Customer customer = Customer.findById(id);
        if (customer == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(customer).build();
    }

    @POST
    @Transactional
    @Operation(summary = "Create a new customer")
    public Response createCustomer(Customer customer) {
        customer.persist();
        return Response.status(Response.Status.CREATED).entity(customer).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    @Operation(summary = "Delete a customer")
    public Response deleteCustomer(@PathParam("id") Long id) {
        Customer customer = Customer.findById(id);
        if (customer == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        customer.delete();
        return Response.status(Response.Status.NO_CONTENT).build();
    }
}

// Made with Bob
