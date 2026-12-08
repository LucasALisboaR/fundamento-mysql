//package br.com;
//
//import java.io.IOException;
//import java.util.List;
//
//import javax.servlet.ServletException;
//import javax.servlet.annotation.WebServlet;
//import javax.servlet.http.HttpServlet;
//import javax.servlet.http.HttpServletRequest;
//import javax.servlet.http.HttpServletResponse;
//
//import br.com.dao.TaskDAO;
//import br.com.model.Task;
//
//@WebServlet("/tasks")
//public class TaskServlet extends HttpServlet {
//
//    private static final long serialVersionUID = 1L;
//    
//	private final TaskDAO dao = new TaskDAO();
//
//    @Override
//    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
//            throws ServletException, IOException {
//
//    	List<Task> tasks = dao.findAll();
//    	
//        req.setAttribute("tasks", tasks);
//        req.getRequestDispatcher("tasks.jsp").forward(req, resp);
//    }
//
//    @Override
//    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
//            throws IOException {
//
//        String title = req.getParameter("title");
//        System.out.println(title);
//
//        Task task = new Task();
//        task.setTitle(title);
//        task.setCompleted(false);
//
//        dao.save(task);
//        resp.sendRedirect("tasks");
//    }
//    
//    
//
//}
