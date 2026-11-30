package com.examora.controller;

import com.examora.dao.TestimonialDAO;
import com.examora.model.Testimonial;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/PublicTestimonialsServlet")
public class PublicTestimonialsServlet extends HttpServlet {

    private final TestimonialDAO testimonialDAO = new TestimonialDAO();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        try {
            List<Testimonial> testimonials =
                    testimonialDAO.findPublished();

            request.setAttribute(
                    "publishedTestimonials",
                    testimonials
            );

        } catch (SQLException e) {
            getServletContext().log(
                    "Gagal mengambil testimonial publik", e
            );

            request.setAttribute(
                    "publishedTestimonials",
                    new ArrayList<Testimonial>()
            );
        }

        request.getRequestDispatcher(
                "/WEB-INF/views/public-testimonials.jsp"
        ).include(request, response);
    }
}