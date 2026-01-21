package com.expenseshare;

import com.expenseshare.dao.ExpenseDAO;
import com.expenseshare.model.Category;
import java.util.List;

public class DebugCategories {
    public static void main(String[] args) {
        try {
            ExpenseDAO dao = new ExpenseDAO();
            List<Category> cats = dao.getCategories();
            System.out.println("Categories found: " + cats.size());
            for (Category c : cats) {
                System.out.println("- " + c.getName());
            }
        } catch (Exception e) {
            System.out.println("DEBUG_ERROR: " + e.getMessage());
            Throwable cause = e.getCause();
            if (cause != null) {
                System.out.println("DEBUG_CAUSE: " + cause.getMessage());
            }
        }
    }
}
