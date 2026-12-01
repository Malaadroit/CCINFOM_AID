package members;

import java.sql.*;
import java.time.*;
import java.util.*;

public class Member3 extends Member{
	// ENUM values
	public String[] PRIORITIES = {"Routine", "Priority", "Urgent"};
	public String[] REQ_STATES = {"Submitted", "UnderReview", "Approved", "Rejected", "Cancelled"};
	public String[] LINE_STATES = {"Pending", "Approved", "Rejected"};

	public Scanner sc = new Scanner(System.in);
	private Connection conn;

	public Member3(Connection connection){
		this.conn = connection;
	}

	private Connection activeConn(Connection passedConn){
		return (this.conn != null) ? this.conn : passedConn;
	}

	/* --- CRUD FUNCTIONS: IDENTIFY TABLE (requests/requestlines) --- */
	@Override
	public void CreateRecord(Connection conn, int chosenTable){
		Connection db = activeConn(conn);
		try{
			if(chosenTable == 3)
				createReq(db);
			else if(chosenTable == 4)
				createReqLine(db);
			else
				System.out.println("Invalid table choice.");
		} catch(Exception e){
			System.out.println("ERROR! " + e.getMessage());
		}
	}

	@Override
	public void ReadRecord(Connection conn, int chosenTable){
		Connection db = activeConn(conn);
		try{
			if(chosenTable == 3){
				int total = showRequests(db, "", new ArrayList<>());
				if(total == 0)
					System.out.println("\nNo requests found.");
				else{
					System.out.print("\nRequest Number: ");
					String reqNo = sc.nextLine().trim();

					if(!reqNo.isEmpty()) // Opens request, requestlines, and distributions linked to them
						requestDetails(db, reqNo);
				}
			} else if(chosenTable == 4){
				String reqNo = getText("Request Number: ", 24);
				showLines(db, reqNo, "", new ArrayList<>());
			} else
				System.out.println("\nInvalid table choice.");
		} catch(SQLException e){
			System.out.println("\nERROR! " + e.getMessage());
		}
	}

	@Override
	public void UpdateRecord(Connection conn, int chosenTable){
		Connection db = activeConn(conn);
		try{
			if(chosenTable == 3)
				updateRequest(db);
			else if(chosenTable == 4)
				updateReqLine(db);
			else
				System.out.println("Invalid table choice.");
		} catch(Exception e){
			System.out.println("ERROR! " + e.getMessage());
		}
	}

	@Override
	public void DeleteRecord(Connection conn, int chosenTable){
		Connection db = activeConn(conn);
		try{
			if(chosenTable == 3)
				delRequest(db);
			else if(chosenTable == 4)
				delReqLine(db);
			else
				System.out.println("Invalid table choice.");
		} catch(Exception e){
			System.out.println("ERROR! " + e.getMessage());
		}
	}

	@Override
	public void SearchRecord(Connection conn, int chosenTable){
		Connection db = activeConn(conn);
		try{
			if(chosenTable == 3)
				searchReqMenu(db);
			else if(chosenTable == 4)
				searchReqLinesMenu(db);
			else
				System.out.println("Invalid table choice.");
		} catch(Exception e){
			System.out.println("ERROR! " + e.getMessage());
		}
	}

	/* --- CRUD FUNCTIONS: Create --- */
	private void createReq(Connection conn) throws SQLException{
		boolean done = false;

		// Loops until inputs are confirmed and committed
		while(!done){
			System.out.println("\n--- Create New Request ---");
			String reqNo = getText("Request Number: ", 24);

			if(exists(conn, "SELECT * FROM requests WHERE req_no = ?", reqNo))
				System.out.println("ERROR! Request number already exists.");
			else{
				String unitNo = getText("Unit Number: ", 16);
				String unitName = findInputDB(conn, "SELECT unitname FROM units WHERE unit_no = ?", unitNo);
				if(unitName == null)
					System.out.println("ERROR! Unit not found.");
				else{
					System.out.println("Unit Name: " + unitName);
					String unitRef = getText("Source Reference (UnitRef): ", 60);

					// unitRef must be unique per unitNo
					if(exists(conn, "SELECT * FROM requests WHERE unit_no = ? AND unitref = ?", unitNo, unitRef))
						System.out.println("ERROR! This unit already has a request with that source reference.");
					else{
						String purpose = getText("Purpose: ", 500);
						String priority = getChoice("Priority", PRIORITIES);
						LocalDate needBy = getDate("Needed By (YYYY-MM-DD): ", true);

						List<String> itemCodes = new ArrayList<>();
						List<Integer> reqQtys = new ArrayList<>();

						System.out.println("--- Add Requested Items (Once done, leave blank) ---");
						boolean addingItems = true;

						while(addingItems){
							System.out.print("Item Code: ");
							String itemCode = sc.nextLine().trim();
							if(itemCode.isEmpty()) addingItems = false; // Stops adding once empty
							else{
								String itemName = findInputDB(conn, "SELECT itemname FROM items WHERE itemcode = ?", itemCode);
								if(itemName == null)
									System.out.println("ERROR! Item code does not exist.");
								else if(itemCodes.contains(itemCode))
									System.out.println("ERROR! Duplicate item on the same request is not allowed.");
								else{
									System.out.println("Item: " + itemName);
									int qty = getInt("Requested Quantity: ", 1, Integer.MAX_VALUE);
									itemCodes.add(itemCode);
									reqQtys.add(qty);
								}
							}
						}

						if(itemCodes.isEmpty())
							System.out.println("ERROR! At least one item line is required.");
						else if(confirmAction("Confirm saving request " + reqNo + " with " + itemCodes.size() + " line/s? (Y/N): ")){
							LocalDateTime receivedAt = LocalDateTime.now();
							boolean prevAutoCommit = conn.getAutoCommit();
							conn.setAutoCommit(false);
							try{
								// new requests start with ReqStat = Submitted & no final decided timestamp
								try(PreparedStatement ps = conn.prepareStatement(
										"INSERT INTO requests (req_no, unit_no, unitref, received, purpose, priority, needby, reqstat, decided) "
										+ "VALUES (?, ?, ?, ?, ?, ?, ?, 'Submitted', NULL)")){
									ps.setString(1, reqNo);
									ps.setString(2, unitNo);
									ps.setString(3, unitRef);
									ps.setTimestamp(4, Timestamp.valueOf(receivedAt));
									ps.setString(5, purpose);
									ps.setString(6, priority);
									ps.setDate(7, java.sql.Date.valueOf(needBy));
									ps.executeUpdate();
								}
								// new reqlines start with LineStat = Pending & null apprqty
								try(PreparedStatement linePs = conn.prepareStatement(
										"INSERT INTO requestlines (req_no, line_no, itemcode, reqqty, apprqty, linestat, reason) "
										+ "VALUES (?, ?, ?, ?, NULL, 'Pending', NULL)")){
									for(int i = 0; i < itemCodes.size(); i++){
										linePs.setString(1, reqNo);
										linePs.setInt(2, i + 1);
										linePs.setString(3, itemCodes.get(i));
										linePs.setInt(4, reqQtys.get(i));
										linePs.executeUpdate();
									}
								}
								conn.commit();
								System.out.println("Saved request " + reqNo + " with " + itemCodes.size() + " line(s).");
								done = true;
							} catch(SQLException e){
								conn.rollback();
								throw e;
							} finally{
								conn.setAutoCommit(prevAutoCommit);
							}
						} else
							System.out.println("Not saved. Please try again.");
					}
				}
			}
		}
	}

	private void createReqLine(Connection conn) throws SQLException{
		boolean done = false;
		while(!done){
			System.out.println("\n--- Add Request Line ---");
			String reqNo = getText("Request Number: ", 24);
			String state = findInputDB(conn, "SELECT reqstat FROM requests WHERE req_no = ?", reqNo);
			
			if(state == null)
				System.out.println("ERROR! Request not found.");
			else if(!state.equals("Submitted") && !state.equals("UnderReview"))
				System.out.println("ERROR! Lines can only be added while the request is Submitted or UnderReview.");
			else{
				String itemCode = getText("Item Code: ", 16);
				String itemName = findInputDB(conn, "SELECT itemname FROM items WHERE itemcode = ?", itemCode);
				if(itemName == null)
					System.out.println("ERROR! Item not found.");
				else if(exists(conn, "SELECT * FROM requestlines WHERE req_no = ? AND itemcode = ?", reqNo, itemCode))
					System.out.println("ERROR! Item is already on this request.");
				else{
					int lineNo = Integer.parseInt(findInputDB(conn, "SELECT COALESCE(MAX(line_no), 0) + 1 FROM requestlines WHERE req_no = ?", reqNo));
					if(exists(conn, "SELECT * FROM requestlines WHERE req_no = ? AND line_no = ?", reqNo, lineNo))
						System.out.println("ERROR! Line Number already exists on this request.");
					else{
						int reqQty = getInt("Requested Quantity: ", 1, Integer.MAX_VALUE);
						String err = checkReqLine("Pending", null, reqQty, null);
						if(err != null)
							System.out.println("ERROR! " + err);
						else if(confirmAction("Confirm adding line " + lineNo + " (" + itemName + ", qty " + reqQty + ") to " + reqNo + "? (Y/N): ")){
							try(PreparedStatement ps = conn.prepareStatement(
									"INSERT INTO requestlines (req_no, line_no, itemcode, reqqty, apprqty, linestat, reason) "
									+ "VALUES (?, ?, ?, ?, NULL, 'Pending', NULL)")){
								ps.setString(1, reqNo);
								ps.setInt(2, lineNo);
								ps.setString(3, itemCode);
								ps.setInt(4, reqQty);
								ps.executeUpdate();
							}
							System.out.println("Added line " + lineNo + " (" + itemName + ") to request " + reqNo + ".");
							done = true;
						} else
							System.out.println("Not saved. Please try again.");
					}
				}
			}
		}
	}

	/* --- CRUD FUNCTIONS: Update --- */
	private void updateRequest(Connection conn) throws SQLException{
		boolean done = false;
		boolean prevAutoCommit = conn.getAutoCommit();
		conn.setAutoCommit(false);
		try{
		while(!done){
			System.out.println("\n--- Update Request ---");
			String reqNo = getText("Request Number: ", 24);

			LocalDateTime received = null;
			String currPurpose = null, currPriority = null, currState = null, currReviewer = null, currRemarks = null;
			Timestamp currDecided = null;
			boolean foundReq = false;

			try(PreparedStatement ps = conn.prepareStatement(
					"SELECT received, purpose, priority, reqstat, decided, reviewby, remarks "
					+ "FROM requests WHERE req_no = ?")){
				ps.setString(1, reqNo);
				try(ResultSet rs = ps.executeQuery()){
					if(rs.next()){
						foundReq = true;
						received = rs.getTimestamp("received").toLocalDateTime();
						currPurpose = rs.getString("purpose");
						currPriority = rs.getString("priority");
						currState = rs.getString("reqstat");
						currDecided = rs.getTimestamp("decided");
						currReviewer = rs.getString("reviewby");
						currRemarks = rs.getString("remarks");
					}
				}
			}

			if(!foundReq)
				System.out.println("ERROR! Request not found.");
			else if("Cancelled".equals(currState))
				System.out.println("ERROR! A cancelled request keeps its explanation and cannot be changed.");
			else{
				showLines(conn, reqNo, "", new ArrayList<>());

				// optional text for string; optional field for enums
				String purpose = getOptionalText("Purpose [" + currPurpose + "]: ", 500, currPurpose);
				String priority = getOptionalField("Priority [" + currPriority + "]", PRIORITIES, currPriority);
				String reviewer = getOptionalText("Reviewer [" + hasNoValue(currReviewer) + "]: ", 120, currReviewer);
				String remarks = getOptionalText("Remarks [" + hasNoValue(currRemarks) + "]: ", 500, currRemarks);

				System.out.print("Check line items now? (Y/N): ");
				if(sc.nextLine().trim().equalsIgnoreCase("y")){
					checkLines(conn, reqNo);
					showLines(conn, reqNo, "", new ArrayList<>());
				}

				String newState = getOptionalField("Request State [" + currState + "]", REQ_STATES, currState);
				int[] counts = lineStatesCtr(conn, reqNo); // [total, approved, rejected, pending]
				boolean invalidState = false;
				// approved requests require all lines checked & have >= 1 approved line
				if("Approved".equals(newState) && (counts[0] == 0 || counts[3] > 0 || counts[1] == 0)){
					System.out.println("ERROR! Approved requires all lines assessed and at least one Approved line.");
					invalidState = true;
					conn.rollback();
				// rejected requests require all lines to be rejected
				} else if("Rejected".equals(newState) && (counts[0] == 0 || counts[2] != counts[0])){
					System.out.println("ERROR! Rejected requires every line to be Rejected.");
					invalidState = true;
					conn.rollback();
				} else if(("Submitted".equals(newState) || "UnderReview".equals(newState)) && counts[0] > 0 && counts[3] == 0){
					System.out.println("ERROR! Every line is assessed, so the request must be Approved or Rejected.");
					invalidState = true;
					conn.rollback();
				} else if("Cancelled".equals(newState) && exists(conn, "SELECT * FROM distributions WHERE req_no = ?", reqNo)){
					System.out.println("ERROR! This request already has distributions and cannot be cancelled.");
					invalidState = true;
					conn.rollback();
				}

				if(!invalidState){
					LocalDateTime decided = null;
					if("Approved".equals(newState) || "Rejected".equals(newState)){
						LocalDate chosenDate = getDate("Decision Date (YYYY-MM-DD): ", false);
						if(chosenDate != null){
							LocalDateTime startOfChosen = chosenDate.atStartOfDay();
							decided = startOfChosen.isBefore(received) ? received : startOfChosen;
						} else if(currDecided != null) decided = currDecided.toLocalDateTime();
						else{
							LocalDateTime now = LocalDateTime.now();
							decided = now.isBefore(received) ? received : now;
						}
					}

					String err = checkRequest(newState, received, decided, remarks);
					if(err != null){
						System.out.println("ERROR! " + err); 
						conn.rollback();
					}
					else if(confirmAction("Confirm updating request " + reqNo + " to state [" + newState + "]? (Y/N): ")){
						try(PreparedStatement upd = conn.prepareStatement(
								"UPDATE requests SET purpose = ?, priority = ?, reqstat = ?, decided = ?, reviewby = ?, remarks = ? "
								+ "WHERE req_no = ?")){
							upd.setString(1, purpose);
							upd.setString(2, priority);
							upd.setString(3, newState);

							if(decided == null) upd.setNull(4, Types.TIMESTAMP);
							else upd.setTimestamp(4, Timestamp.valueOf(decided));

							upd.setString(5, reviewer);
							upd.setString(6, remarks);
							upd.setString(7, reqNo);
							upd.executeUpdate();
							conn.commit();
						}
						System.out.println("Request " + reqNo + " updated.");
						done = true;
					} else{
						System.out.println("Not saved. Please try again."); 
						conn.rollback();
					}
				}
			}
		}
		} finally{
			conn.rollback();
			conn.setAutoCommit(prevAutoCommit);
		}
	}

	private void checkLines(Connection conn, String reqNo) throws SQLException{
		boolean assessing = true;
		while(assessing){
			System.out.print("Line Number: ");
			String input = sc.nextLine().trim();
			if(input.isEmpty())
				assessing = false;
			else{
				try{
					int lineNo = Integer.parseInt(input);
					applyLineDec(conn, reqNo, lineNo);
				} catch(NumberFormatException e){
					System.out.println("ERROR! Enter a valid line number.");
				}
			}
		}
	}

	private void updateReqLine(Connection conn) throws SQLException{
		System.out.println("\n--- Update Request Line ---");
		String reqNo = getText("Request Number: ", 24);
		int lineNo = getInt("Line Number: ", 1, Integer.MAX_VALUE);
		applyLineDec(conn, reqNo, lineNo);
	}
	
	private void applyLineDec(Connection conn, String reqNo, int lineNo) throws SQLException{
		boolean done = false;
		while(!done){
			int reqQty = 0;
			Integer currAppr = null;
			String currStat = null, currReason = null;
			boolean foundLine = false;

			try(PreparedStatement ps = conn.prepareStatement(
					"SELECT reqqty, apprqty, linestat, reason FROM requestlines WHERE req_no = ? AND line_no = ?")){
				ps.setString(1, reqNo);
				ps.setInt(2, lineNo);
				try(ResultSet rs = ps.executeQuery()){
					if(rs.next()){
						foundLine = true;
						reqQty = rs.getInt("reqqty");
						Object apprObj = rs.getObject("apprqty");
						currAppr = (apprObj == null) ? null : ((Number) apprObj).intValue();
						currStat = rs.getString("linestat");
						currReason = rs.getString("reason");
					}
				}
			}

			if(!foundLine){
				System.out.println("ERROR! Line " + lineNo + " not found on request " + reqNo + ".");
				done = true;
			} else if(exists(conn, "SELECT * FROM distriblines WHERE req_no = ? AND reqline = ?", reqNo, lineNo)){
				System.out.println("ERROR! This line is used by a distribution, so its approval is locked.");
				done = true;
			} else{
				int currReleased = getRelQty(conn, reqNo, lineNo);
				String newStat = getOptionalField("Line State [" + currStat + "]", LINE_STATES, currStat);
				Integer newAppr = null;
				boolean validChoice = true;

				// checks linestat
				if("Pending".equals(newStat)){
					if(currReleased > 0){
						System.out.println("ERROR! Cannot set line back to Pending with released quantities (" + currReleased + ").");
						validChoice = false;
					} else
						newAppr = null;
				} else if("Approved".equals(newStat)){
					int defaultQty = (currAppr != null && currAppr >= 1 && currAppr <= reqQty) ? currAppr : reqQty;
					newAppr = getInt("Approved Qty (1.." + reqQty + ", current " + defaultQty + "): ", 1, reqQty);
					if(newAppr < currReleased){
						System.out.println("ERROR! Approved qty cannot be less than already released qty (" + currReleased + ").");
						validChoice = false;
					}
				} else if("Rejected".equals(newStat)){
					if(currReleased > 0){
						System.out.println("ERROR! Cannot reject a line that already has released quantities (" + currReleased + ").");
						validChoice = false;
					} else
						newAppr = 0;
				}
				// checks & confirms info once linestat matches with spec requirements
				if(validChoice){
					String reason = getOptionalText("Reason [" + hasNoValue(currReason) + "]: ", 500, currReason);
					String err = checkReqLine(newStat, newAppr, reqQty, reason);

					if(err != null)
						System.out.println("ERROR! " + err);
					else if(confirmAction("Confirm saving line " + lineNo + " as [" + newStat + "]? (Y/N): ")){
						try(PreparedStatement upd = conn.prepareStatement(
								"UPDATE requestlines SET apprqty = ?, linestat = ?, reason = ? WHERE req_no = ? AND line_no = ?")){
							if(newAppr == null) upd.setNull(1, Types.INTEGER);
							else upd.setInt(1, newAppr);

							upd.setString(2, newStat);
							upd.setString(3, reason);
							upd.setString(4, reqNo);
							upd.setInt(5, lineNo);
							upd.executeUpdate();
						}
						System.out.println("Line " + lineNo + " saved (original requested qty stays " + reqQty + ").");
						done = true;
					} else
						System.out.println("Not saved. Please try again.");
				}
			}
		}
	}

	/* --- CRUD FUNCTIONS: Delete --- */
	private void delRequest(Connection conn) throws SQLException{
		boolean done = false;
		while(!done){
			String reqNo = getText("Delete Request Number: ", 24);
			if(!exists(conn, "SELECT * FROM requests WHERE req_no = ?", reqNo))
				System.out.println("ERROR! Request not found.");
			else if(exists(conn, "SELECT * FROM distributions WHERE req_no = ?", reqNo)
					|| exists(conn, "SELECT * FROM distriblines WHERE req_no = ?", reqNo)){
				System.out.println("ERROR! Cannot delete a request that has distribution or release records.");
				done = true;
			} else if("Cancelled".equals(findInputDB(conn, "SELECT reqstat FROM requests WHERE req_no = ?", reqNo))
				|| exists(conn, "SELECT * FROM requestlines WHERE req_no = ? AND linestat <> 'Pending'", reqNo)){
			System.out.println("ERROR! Decided or cancelled requests are kept as records.");
			done = true;
			} else{
				showLines(conn, reqNo, "", new ArrayList<>());
				if(confirmAction("Delete unreferenced request " + reqNo + " and its lines? (Y/N): ")){
					boolean prevAutoCommit = conn.getAutoCommit();
					conn.setAutoCommit(false);
					try{
						try(PreparedStatement delLines = conn.prepareStatement("DELETE FROM requestlines WHERE req_no = ?")){
							delLines.setString(1, reqNo);
							delLines.executeUpdate();
						}
						try(PreparedStatement delReq = conn.prepareStatement("DELETE FROM requests WHERE req_no = ?")){
							delReq.setString(1, reqNo);
							delReq.executeUpdate();
						}
						conn.commit();
						System.out.println("Deleted request " + reqNo + ".");
						done = true;
					} catch(SQLException e){
						conn.rollback();
						throw e;
					} finally{
						conn.setAutoCommit(prevAutoCommit);
					}
				} else
					System.out.println("Not deleted. Please try again.");
			}
		}
	}

	private void delReqLine(Connection conn) throws SQLException{
		boolean done = false;
		while(!done){
			String reqNo = getText("Request Number: ", 24);
			int lineNo = getInt("Delete Line Number: ", 1, Integer.MAX_VALUE);

			if(exists(conn, "SELECT * FROM distriblines WHERE req_no = ? AND reqline = ?", reqNo, lineNo)){
				System.out.println("ERROR! Cannot remove a line referenced by distribution records.");
				done = true;
			} else if(!"Pending".equals(findInputDB(conn, "SELECT linestat FROM requestlines WHERE req_no = ? AND line_no = ?", reqNo, lineNo))){
				System.out.println("ERROR! Line not found, or already decided. Only a Pending line can be removed.");
				done = true;
			} else if(!Arrays.asList("Submitted", "UnderReview").contains(findInputDB(conn, "SELECT reqstat FROM requests WHERE req_no = ?", reqNo))){
				System.out.println("ERROR! Lines can only be removed while the request is Submitted or UnderReview.");
				done = true;
			} else if(lineStatesCtr(conn, reqNo)[0] <= 1){
				System.out.println("ERROR! A request must keep at least one line. Delete the request instead.");
				done = true;
			} else if(lineNo != Integer.parseInt(findInputDB(conn, "SELECT MAX(line_no) FROM requestlines WHERE req_no = ?", reqNo))){
				System.out.println("ERROR! Only the last line of a request can be removed.");
				done = true;
			} else if(confirmAction("Remove line " + lineNo + " from request " + reqNo + "? (Y/N): ")){
				try(PreparedStatement ps = conn.prepareStatement("DELETE FROM requestlines WHERE req_no = ? AND line_no = ?")){
					ps.setString(1, reqNo);
					ps.setInt(2, lineNo);
					int rows = ps.executeUpdate();
					System.out.println(rows>0 ? "Line removed." : "Line not found.");
				}
				done = true;
			} else
				System.out.println("Not deleted. Please try again.");
		}
	}

	/* --- CRUD FUNCTIONS: Helper Function for Search Menu --- */
	public void searchReqMenu(Connection conn){
		try{
			System.out.println("\n--- Search Requests ---");
			System.out.println("[1] By Office Reference (ReqNo)");
			System.out.println("[2] By Source Reference (UnitRef)");
			System.out.println("[3] By Unit Number");
			System.out.println("[4] By Unit Name");
			System.out.println("[5] By Purpose Text");
			System.out.println("[6] By Priority");
			System.out.println("[7] By Current State");
			System.out.println("[8] By Received Date Range");
			System.out.println("[9] By Decided Date Range");

			int choice = getInt("Choice: ", 1, 9);
			String where = "";
			List<Object> reqFields = new ArrayList<>();
			boolean validRange = true;

			switch(choice){
				case 1 -> {
					where = "R.req_no = ?";
					reqFields.add(getText("ReqNo: ", 24));
				}
				case 2 -> {
					where = "R.unitref LIKE ?";
					reqFields.add("%" + getText("UnitRef: ", 60) + "%");
				}
				case 3 -> {
					where = "R.unit_no = ?";
					reqFields.add(getText("Unit No: ", 16));
				}
				case 4 -> {
					where = "U.unitname LIKE ?";
					reqFields.add("%" + getText("Unit Name: ", 150) + "%");
				}
				case 5 -> {
					where = "R.purpose LIKE ?";
					reqFields.add("%" + getText("Purpose text: ", 500) + "%");
				}
				case 6 -> {
					where = "R.priority = ?";
					reqFields.add(getChoice("Priority", PRIORITIES));
				}
				case 7 -> {
					where = "R.reqstat = ?";
					reqFields.add(getChoice("Current State", REQ_STATES));
				}
				case 8 -> { // Received
					LocalDate start = getDate("Start Received Date (YYYY-MM-DD): ", true);
					LocalDate end = getDate("End Received Date (YYYY-MM-DD): ", true);
					if(end.isBefore(start)){
						System.out.println("ERROR! End date cannot be before start date.");
						validRange = false;
					} else{
						where = "R.received >= ? AND R.received < ?";
						reqFields.add(Timestamp.valueOf(start.atStartOfDay()));
						reqFields.add(Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
					}
				}
				case 9 -> { // Decided
					LocalDate start = getDate("Start Decided Date (YYYY-MM-DD): ", true);
					LocalDate end = getDate("End Decided Date (YYYY-MM-DD): ", true);
					if(end.isBefore(start)){
						System.out.println("ERROR! End date cannot be before start date.");
						validRange = false;
					} else{
						where = "R.decided IS NOT NULL AND R.decided >= ? AND R.decided < ?";
						reqFields.add(Timestamp.valueOf(start.atStartOfDay()));
						reqFields.add(Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
					}
				}
			}

			if(validRange){
				int found = showRequests(conn, where, reqFields);
				if(found == 0) System.out.println("No matching requests found.");
				else{
					System.out.print("\nRequest Number: ");
					String selected = sc.nextLine().trim();
					if(!selected.isEmpty()) requestDetails(conn, selected);
				}
			}
		} catch(SQLException e){
			System.out.println("ERROR! " + e.getMessage());
		}
	}

	public void searchReqLinesMenu(Connection conn){
		try{
			String reqNo = getText("Request Number: ", 24);

			if(!exists(conn, "SELECT * FROM requests WHERE req_no = ?", reqNo))
				System.out.println("No request found with number " + reqNo + ".");
			else{
				System.out.println("\n--- Search Request Lines ---");
				System.out.println("[1] All Lines");
				System.out.println("[2] By Line Number");
				System.out.println("[3] By Item Code");
				System.out.println("[4] By Line State");

				int choice = getInt("Choice: ", 1, 4);
				String where = "";
				List<Object> reqLineFields = new ArrayList<>();

				switch(choice){
					case 1 -> { } // shows all lines
					case 2 -> {
						where = "RL.line_no = ?";
						reqLineFields.add(getInt("Line No: ", 1, Integer.MAX_VALUE));
					}
					case 3 -> {
						where = "RL.itemcode = ?";
						reqLineFields.add(getText("Item Code: ", 16));
					}
					case 4 -> {
						where = "RL.linestat = ?";
						reqLineFields.add(getChoice("Line State", LINE_STATES));
					}
				}

				showLines(conn, reqNo, where, reqLineFields);
			}
		} catch(SQLException e){
			System.out.println("ERROR! " + e.getMessage());
		}
	}

	/* --- GENERATE REPORT: Request Decisions by Community Type and Priority --- */
	@Override
	public void MySQLReport(Connection conn){
		Connection db = activeConn(conn);
		try{
			System.out.println("\n--- Report 3: Request Decisions by Community Type and Priority ---");

			LocalDate start = getDate("Start Received Date (YYYY-MM-DD): ", true);
			LocalDate end = getDate("End Received Date (YYYY-MM-DD): ", true);
			if(end.isBefore(start))
				System.out.println("ERROR! End date cannot be before start date.");
			else{
				System.out.print("Locality (Code/Name, Blank = all): ");
				String locality = sc.nextLine().trim();

				System.out.print("Unit Kind (Barangay/EvacuationCenter/CommunityOrg, Blank = all): ");
				String unitKind = sc.nextLine().trim();

				System.out.print("Priority (Routine/Priority/Urgent, Blank = all): ");
				String priority = sc.nextLine().trim();

				System.out.print("Current State (Submitted/UnderReview/Approved/Rejected/Cancelled, Blank = all): ");
				String reqStat = sc.nextLine().trim();

				int minCtr = getInt("Minimum Group Request Count (0 or more): ", 0, Integer.MAX_VALUE);

				StringBuilder sql = new StringBuilder(
						"SELECT U.unittype, R.priority, R.reqstat, "
						+ "COUNT(R.req_no) AS req_count, COUNT(DISTINCT R.unit_no) AS unit_count "
						+ "FROM requests R JOIN units U ON U.unit_no = R.unit_no "
						+ "WHERE R.received >= ? AND R.received < ? ");
				List<Object> reportFields = new ArrayList<>();

				reportFields.add(Timestamp.valueOf(start.atStartOfDay()));
				reportFields.add(Timestamp.valueOf(end.plusDays(1).atStartOfDay()));

				if(!locality.isEmpty()){
					sql.append("AND (U.brgycode = ? OR U.citycode = ? OR U.brgyname LIKE ? OR U.cityname LIKE ?) ");
					reportFields.add(locality);
					reportFields.add(locality);
					reportFields.add("%" + locality + "%");
					reportFields.add("%" + locality + "%");
				}
				if(!unitKind.isEmpty()){
					sql.append("AND U.unittype = ? ");
					reportFields.add(unitKind);
				}
				if(!priority.isEmpty()){
					sql.append("AND R.priority = ? ");
					reportFields.add(priority);
				}
				if(!reqStat.isEmpty()){
					sql.append("AND R.reqstat = ? ");
					reportFields.add(reqStat);
				}

				sql.append("GROUP BY U.unittype, R.priority, R.reqstat ");

				if(minCtr > 0){
					sql.append("HAVING COUNT(R.req_no) >= ? ");
					reportFields.add(minCtr);
				}

				sql.append("ORDER BY req_count DESC, U.unittype, R.priority, R.reqstat");

				System.out.printf("%nTitle: %s | Owner: %s | Received: %s to %s%n",
						"Request Decisions by Community Type and Priority", "Member 3", start, end);
				System.out.printf("Filters: locality=%s, kind=%s, priority=%s, state=%s, minCtr=%d%n%n",
						emptyAsAll(locality), emptyAsAll(unitKind), emptyAsAll(priority), emptyAsAll(reqStat), minCtr);

				String fmt = "%-18s || %-10s || %-12s || %-14s || %-14s%n";
				System.out.printf(fmt, "CommunityType", "Priority", "CurrentState", "RequestCount", "DistinctUnits");

				int rows = 0;
				try(PreparedStatement ps = db.prepareStatement(sql.toString())){
					combineFields(ps, reportFields);
					try(ResultSet rs = ps.executeQuery()){
						while(rs.next()){
							rows++;
							System.out.printf(fmt,
									hasNoValue(rs.getString("unittype")),
									hasNoValue(rs.getString("priority")),
									hasNoValue(rs.getString("reqstat")),
									rs.getInt("req_count"),
									rs.getInt("unit_count"));
						}
					}
				}
				if(rows == 0)
					System.out.println("No groups matched your inputted fields.");
			}
		} catch(SQLException e){
			System.out.println("ERROR! " + e.getMessage());
		}
	}

	/* --- Helper Functions for Display & SQL Queries --- */
	private void requestDetails(Connection conn, String reqNo) throws SQLException{
		if(!exists(conn, "SELECT * FROM requests WHERE req_no = ?", reqNo))
			System.out.println("Request " + reqNo + " not found.");
		else{
			System.out.println("\n--- Request Lines ---");
			showLines(conn, reqNo, "", new ArrayList<>());
			showDistribtns(conn, reqNo);
		}
	}

	private int showRequests(Connection conn, String where, List<Object> fields) throws SQLException{
		String sql = "SELECT R.*, U.unitname FROM requests R JOIN units U ON U.unit_no = R.unit_no";
		if(!where.isEmpty())
			sql += " WHERE " + where;

		sql += " ORDER BY R.received DESC, R.req_no";

		int rows = 0;
		try(PreparedStatement ps = conn.prepareStatement(sql)){
			combineFields(ps, fields);
			try(ResultSet rs = ps.executeQuery()){
				while(rs.next()){
					rows++;
					System.out.println(
							"RequestNo: " + hasNoValue(rs.getString("req_no")) +
							"\nUnitNo: " + hasNoValue(rs.getString("unit_no")) +
							"\nUnitRef: " + hasNoValue(rs.getString("unitref")) +
							"\nReceived: " + hasNoValue(Objects.toString(rs.getTimestamp("received"), null)) +
							"\nPurpose: " + hasNoValue(rs.getString("purpose")) +
							"\nPriority: " + hasNoValue(rs.getString("priority")) +
							"\nNeedBy: " + hasNoValue(Objects.toString(rs.getDate("needby"), null)) +
							"\nReqStat: " + hasNoValue(rs.getString("reqstat")) +
							"\nDecided: " + hasNoValue(Objects.toString(rs.getTimestamp("decided"), null)) +
							"\nReviewBy: " + hasNoValue(rs.getString("reviewby")) +
							"\nRemarks: " + hasNoValue(rs.getString("remarks")) +
							"\nUnitName: " + hasNoValue(rs.getString("unitname")));
					System.out.println();
				}
			}
		}
		return rows;
	}

	private void showLines(Connection conn, String reqNo, String addnWhere, List<Object> extrafields) throws SQLException{
		String sql = "SELECT RL.line_no, RL.itemcode, I.itemname, I.unit, RL.reqqty, RL.apprqty, RL.linestat, RL.reason "
				+ "FROM requestlines RL JOIN items I ON RL.itemcode = I.itemcode WHERE RL.req_no = ?";
		if(!addnWhere.isEmpty())
			sql += " AND " + addnWhere;
		sql += " ORDER BY RL.line_no";

		List<Object> allfields = new ArrayList<>();
		allfields.add(reqNo);
		allfields.addAll(extrafields);

		int rows = 0;
		try(PreparedStatement ps = conn.prepareStatement(sql)){
			combineFields(ps, allfields);
			try(ResultSet rs = ps.executeQuery()){
				while(rs.next()){
					rows++;
					Object appr = rs.getObject("apprqty");
					String apprLabel = (appr == null) ? "Undecided" : String.valueOf(appr);
					System.out.print(
							"\nLineNo: " + hasNoValue(rs.getString("line_no"))+
							"\nItemCode: " +hasNoValue(rs.getString("itemcode"))+
							"\nItemName: " +hasNoValue(rs.getString("itemname"))+
							"\nUnit: " +hasNoValue(rs.getString("unit"))+
							"\nRequested: " +hasNoValue(rs.getString("reqqty"))+
							"\nApproved: " +apprLabel+
							"\nLineStat: " +hasNoValue(rs.getString("linestat"))+
							"\nReason: " +hasNoValue(rs.getString("reason")));
					System.out.println();
				}
			}
		}
		if(rows == 0)
			System.out.println("No request lines found.");
	}

	private void showDistribtns(Connection conn, String reqNo) throws SQLException{
		System.out.println("\n--- Linked Distributions For Reference ---");

		int rows = 0;
		try(PreparedStatement ps = conn.prepareStatement(
				"SELECT dist_no, created, planat, released, ackat, diststat "
				+ "FROM distributions WHERE req_no = ? ORDER BY created DESC, dist_no")){
			ps.setString(1, reqNo);
			try(ResultSet rs = ps.executeQuery()){
				while(rs.next()){
					rows++;
					System.out.print(
							"\nDistNo: " +hasNoValue(rs.getString("dist_no"))+
							"\nCreated: " +hasNoValue(Objects.toString(rs.getTimestamp("created"), null))+
							"\nPlannedAt: " +hasNoValue(Objects.toString(rs.getTimestamp("planat"), null))+
							"\nReleasedAt: " +hasNoValue(Objects.toString(rs.getTimestamp("released"), null))+
							"\nAcknowledgedAt: " +hasNoValue(Objects.toString(rs.getTimestamp("ackat"), null))+
							"\nDistStat: " +hasNoValue(rs.getString("diststat")));
					System.out.println();
				}
			}
		}
		if(rows==0)
			System.out.println("No distributions linked to this request.");
	}

	private int[] lineStatesCtr(Connection conn, String reqNo) throws SQLException{
		int[] c = new int[4]; // [total, approved, rejected, pending]
		try(PreparedStatement ps = conn.prepareStatement("SELECT linestat FROM requestlines WHERE req_no = ?")){
			ps.setString(1, reqNo);
			try(ResultSet rs = ps.executeQuery()){
				while(rs.next()){
					c[0]++;
					String st = rs.getString("linestat");
					if("Approved".equals(st)) c[1]++;
					else if("Rejected".equals(st)) c[2]++;
					else c[3]++;
				}
			}
		}
		return c;
	}

	private int getRelQty(Connection conn, String reqNo, int lineNo) throws SQLException{
		try(PreparedStatement ps = conn.prepareStatement(
				"SELECT COALESCE(SUM(DL.relqty), 0) FROM distriblines DL "
				+ "JOIN distributions D ON D.dist_no = DL.dist_no "
				+ "WHERE DL.req_no = ? AND DL.reqline = ? AND D.diststat IN ('Released', 'Acknowledged')")){
			ps.setString(1, reqNo);
			ps.setInt(2, lineNo);
			try(ResultSet rs = ps.executeQuery()){
				return rs.next() ? rs.getInt(1) : 0;
			}
		}
	}

	private boolean exists(Connection conn, String sql, Object... fields) throws SQLException{
		return findInputDB(conn, sql, fields) != null;
	}

	private String findInputDB(Connection conn, String sql, Object... fields) throws SQLException{
		try(PreparedStatement ps = conn.prepareStatement(sql)){
			combineFields(ps, Arrays.asList(fields));
			try(ResultSet rs = ps.executeQuery()){
				return rs.next() ? rs.getString(1) : null;
			}
		}
	}

	private void combineFields(PreparedStatement ps, List<Object> fields) throws SQLException{
		for(int i=0; i<fields.size(); i++){
			ps.setObject(i + 1, fields.get(i));
		}
	}
	/* --- Helper Functions for Input Formatting --- */
	private boolean confirmAction(String prompt){
		while(true){
			System.out.print(prompt);
			String ans = sc.nextLine().trim();
			if(ans.equalsIgnoreCase("y")) return true;
			if(ans.equalsIgnoreCase("n")) return false;
			System.out.println("ERROR! Enter Y or N.");
		}
	}

	private String hasNoValue(String val){
		return (val == null || val.trim().isEmpty()) ? "-" : val;
	}

	private String emptyAsAll(String val){
		return (val == null || val.isEmpty()) ? "All" : val;
	}

	public int getInt(String prompt, int min, int max){
		while(true){
			System.out.print(prompt);
			try{
				int n = Integer.parseInt(sc.nextLine().trim());
				if(n >= min && n <= max) return n;
				System.out.println("ERROR! Enter a number from " + min + " to " + max + ".");
			} catch(NumberFormatException e){
				System.out.println("ERROR! Enter a whole number.");
			}
		}
	}

	private String getText(String prompt, int maxLen){
		while(true){
			System.out.print(prompt);
			String s = sc.nextLine().trim();
			if(!s.isEmpty() && s.length() <= maxLen) return s;
			System.out.println("ERROR! Required (1 to " + maxLen + " chars).");
		}
	}

	private String getOptionalText(String prompt, int maxLen, String current){
		while(true){
			System.out.print(prompt);
			String s = sc.nextLine().trim();
			if(s.isEmpty()) return current;
			if(s.length() <= maxLen) return s;
			System.out.println("ERROR! Max " + maxLen + " characters.");
		}
	}

	private String getChoice(String label, String[] choices){
		System.out.println(label + ":");
		for(int i = 0; i < choices.length; i++){
			System.out.println("  [" + (i + 1) + "] " + choices[i]);
		}
		return choices[getInt("Choice: ", 1, choices.length) - 1];
	}

	private String getOptionalField(String label, String[] choices, String current){
		System.out.println(label + " (0 = keep current):");
		for(int i = 0; i < choices.length; i++){
			System.out.println("  [" + (i + 1) + "] " + choices[i]);
		}
		int input = getInt("Choice: ", 0, choices.length);
		return (input == 0) ? current : choices[input - 1];
	}

	private LocalDate getDate(String prompt, boolean required){
		while(true){
			System.out.print(prompt);
			String s = sc.nextLine().trim();
			if(s.isEmpty() && !required) return null;
			try{
				return LocalDate.parse(s);
			} catch(java.time.format.DateTimeParseException e){
				System.out.println("ERROR! Use YYYY-MM-DD.");
			}
		}
	}
	/* --- Helper Functions for Input Checking --- */
	public static String checkRequest(String reqstat, LocalDateTime received, LocalDateTime decided, String remarks){
		switch(reqstat){
			case "Approved":
			case "Rejected":
				if(decided == null) return "A final decision needs a decided timestamp.";
				if(received != null && decided.isBefore(received)) return "Decided cannot be before received.";
				break;
			case "Submitted":
			case "UnderReview":
			case "Cancelled":
				if(decided != null) return "This state must not have a decided timestamp.";
				break;
			default:
				return "Unknown request state.";
		}
		if("Cancelled".equals(reqstat) && (remarks == null || remarks.trim().isEmpty())){
			return "A cancelled request needs remarks explaining why.";
		}
		return null;
	}

	public static String checkReqLine(String linestat, Integer apprqty, Integer reqqty, String reason){
		if(reqqty == null || reqqty <= 0) return "Requested quantity must be positive.";
		boolean hasReason = reason != null && !reason.trim().isEmpty();
		switch(linestat){
			case "Pending":
				if(apprqty != null) return "Pending line must have no approved quantity.";
				break;
			case "Approved":
				if(apprqty == null || apprqty < 1 || apprqty > reqqty)
					return "Approved quantity must be between 1 and requested quantity.";
				if(apprqty < reqqty && !hasReason)
					return "Reduced approval needs a reason.";
				break;
			case "Rejected":
				if(apprqty == null || apprqty != 0) return "Rejected line must have approved quantity 0.";
				if(!hasReason) return "Rejected line needs a reason.";
				break;
			default:
				return "Unknown line state.";
		}
		return null;
	}
}
