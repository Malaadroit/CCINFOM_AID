package main;


import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Scanner;
import java.sql.Connection;

import members.*;
import appsections.*;

public class App {

	private static Connection conn = null;
	
	public static boolean connect(String dbname, String user, String pw)
	{
		boolean isConnected = false;
		String url = "jdbc:mysql://localhost:3306/" + dbname;
		try {
			Class.forName("com.mysql.cj.jdbc.Driver");
			conn = DriverManager.getConnection(url, user, pw);
			System.out.println("Successfully connected!");
			isConnected = true;
		}
		catch(Exception e)
		{
			e.printStackTrace();
			System.out.println(e.getMessage());
		}
		
		return isConnected;
	}
	
	public static void main(String[] args) {
		String user = "root";
		String pw = "@Daletheman20";
		
		
		
		if(connect("g19_aidreq", user, pw))
		{
			Member1 Seb = new Member1(conn);
			Member2 Dale = new Member2(conn);
			Member3 Monica = new Member3(conn);
			Member4 Ryce = new Member4(conn);
			
			ArrayList<Member> members = new ArrayList<Member>();
			members.add(Seb);
			members.add(Dale);
			members.add(Monica);
			members.add(Ryce);
			Menu mainmenu = new Menu();
			mainmenu.MainMenu(conn, members);
		}
		
		
	}

}
