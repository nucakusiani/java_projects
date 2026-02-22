package org.example.servlets;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import org.example.dto.CreateCategoryDTO;
import org.example.models.Category;
import org.example.utils.HibernateUtil;
import org.hibernate.Session;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/categories/*")
public class CategoryServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException{
        PrintWriter out = res.getWriter();

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.beginTransaction();
            List<Category> rows = session.createQuery("FROM Category", Category.class)
                    .setMaxResults(20)
                    .getResultList();
            session.getTransaction().commit();

            ObjectMapper mapper = new ObjectMapper();
            String response = mapper.writeValueAsString(rows);

            res.setHeader("Content-Type", "application/json");
            out.println(response);
        }catch(Exception e){
            res.setStatus(500);
            out.println("Something went wrong");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException{
        ObjectMapper mapper = new ObjectMapper();
        // parse request payload and convert to CreateCategoryDTO instance
        CreateCategoryDTO dto = mapper.readValue(req.getInputStream(), CreateCategoryDTO.class);

        // start a DB session
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // start a DB transaction
            session.beginTransaction();

            // create a category instance
            Category category = new Category();
            category.setName(dto.name);
            category.setImageUrl(dto.image);



            // write it to DB
            if(dto.name==null || dto.name.isEmpty()){
                Map<String, Object> error = new HashMap<>();
                error.put("message", "Name field is mandatory!");

                String json = mapper.writeValueAsString(error);
                res.setStatus(400);
                res.getWriter().write(json);
                return;
            }
            else if (dto.name.length()>256){
                Map<String, Object> error = new HashMap<>();
                error.put("message", "Name must be less than 256 characters!");

                String json = mapper.writeValueAsString(error);
                res.setStatus(400);
                res.getWriter().write(json);
                return;
            }
            else if(dto.image==null){
                Map<String, Object> error = new HashMap<>();
                error.put("message", "Image field is mandatory!");

                String json = mapper.writeValueAsString(error);
                res.setStatus(400);
                res.getWriter().write(json);
                return;
            }

            else {
                session.persist(category);
            }
            // confirm DB changes
            session.getTransaction().commit();

            res.setStatus(204);


        }
    }


    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        String[] path = req.getPathInfo().split("/");
        if(path.length!=2){
            res.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                    "Method not allowed");
            return;
        }
        int categoryId = 0;
        try  {
            categoryId = Integer.parseInt(path[1]);
        }
         catch (NumberFormatException e){
            res.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                    "Method not allowed");
            return;
        }

        try  (Session session = HibernateUtil.getSessionFactory().openSession()){
            session.beginTransaction();
            Category category = session.find(Category.class, categoryId);
            if(category!=null) {
                session.remove(category);
            }
            session.getTransaction().commit();
        }
    }

}
