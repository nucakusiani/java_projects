package org.example.servlets;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import org.example.dto.CreateCategoryDTO;
import org.example.dto.CreateNewsDTO;
import org.example.models.Category;
import org.example.models.News;
import org.example.utils.DBConnection;
import org.example.utils.HibernateUtil;
import org.hibernate.Session;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import java.util.logging.Level;
import java.util.logging.Logger;


@WebServlet("/news")
public class NewsServlet extends HttpServlet {

    private static final Logger logger = Logger.getLogger(NewsServlet.class.getName());

    public NewsServlet() {
        logger.log(Level.WARNING,
            "dmkndj"
        );
    }

    ;

    // GET all news
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {

        List<News> newsList = new ArrayList<>();
        List<News> rows;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            rows = session.createQuery("FROM News", News.class).setMaxResults(20).getResultList();
            session.getTransaction().commit();
        }

        ObjectMapper mapper = new ObjectMapper();
        String jsonResponse = mapper.writeValueAsString(rows);

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        PrintWriter out = response.getWriter();
        out.print(jsonResponse);
        out.flush();
    }


    // POST new article
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        ObjectMapper mapper = new ObjectMapper();
        // parse request payload and convert to CreateCategoryDTO instance
        CreateNewsDTO dto = mapper.readValue(request.getInputStream(), CreateNewsDTO.class);

        // start a DB session
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            if (dto.title == null || dto.title.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("message", "Title field is mandatory!");

                String json = mapper.writeValueAsString(error);
                response.setStatus(400);
                response.getWriter().write(json);
                return;
            } else if (dto.title.length() > 256) {
                Map<String, Object> error = new HashMap<>();
                error.put("message", "Title must be less than 256 characters!");

                String json = mapper.writeValueAsString(error);
                response.setStatus(400);
                response.getWriter().write(json);
                return;
            } else if (dto.content == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("message", "Content field is mandatory!");

                String json = mapper.writeValueAsString(error);
                response.setStatus(400);
                response.getWriter().write(json);
                return;
            }

            session.beginTransaction();

            News news = new News();
            news.setTitle(dto.title);
            news.setContent(dto.content);

            session.persist(news);
            session.getTransaction().commit();

            response.setStatus(204);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        String[] path = req.getPathInfo().split("/");
        logger.log(Level.FINE, "Operation details: {0}", path.length);
        if (path.length != 2) {
            res.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                    "Method not allowed");
            return;
        }
        int newsId = 0;
        try {
            newsId = Integer.parseInt(path[1]);
        } catch (NumberFormatException e) {
            res.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                    "Method not allowed");
            return;
        }
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            News news = session.find(News.class, newsId);
            if (news != null) {
                session.remove(news);
            }
            session.getTransaction().commit();
        }
    }


}


