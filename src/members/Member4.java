package members;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

import main.*;

public class Member4 extends Member {


	private Connection conn;

	public Member4(Connection connection) {
		this.conn = connection;
	}

	@Override
	public void CreateRecord(Connection conn, int chosenTable) {
		Scanner input = new Scanner(System.in);

		if (chosenTable == 6) {
			String line1 = "SELECT r.req_no, u.unitname, r.priority, r.needby ";
			String line2 = "FROM   requests r ";
			String line3 = "JOIN   units u ON r.unit_no = u.unit_no ";
			String line4 = "WHERE  r.reqstat = 'Approved' ";
			String line5 = "ORDER BY r.req_no ASC";

			String finalStatement = line1 + line2 + line3 + line4 + line5;

			try {
				PreparedStatement statement = conn.prepareStatement(finalStatement);
				ResultSet result = statement.executeQuery();

				boolean hasReqs = false;
				System.out.println("Req No || Requesting Unit || Priority || Need By\n");
				while (result.next()) {
					hasReqs = true;
					System.out.println(result.getString(1) + " || " + result.getString(2)
							+ " || " + result.getString(3) + " || " + result.getString(4) + "\n");
				}

				if (!hasReqs) {
					System.out.println("No approved requests available.");
					return;
				}

				System.out.print("Enter Request No (REQ_NO): ");
				String reqNo = input.nextLine().trim();

				PreparedStatement checkStmt = conn.prepareStatement(
						"SELECT req_no FROM requests WHERE req_no = ? AND reqstat = 'Approved'");
				checkStmt.setString(1, reqNo);
				ResultSet checkRes = checkStmt.executeQuery();
				if (!checkRes.next()) {
					System.out.println("Invalid or unapproved Request No.");
					return;
				}

				PreparedStatement maxStmt = conn.prepareStatement("SELECT MAX(dist_no) FROM distributions");
				ResultSet maxRes = maxStmt.executeQuery();
				String lastCode = null;
				while (maxRes.next()) {
					lastCode = maxRes.getString(1);
				}

				String nextDistNo = "AD-2026-00001";
				if (lastCode != null) {
					Scanner sc = new Scanner(lastCode);
					sc.useDelimiter("-");
					String firstPart = sc.next();
					String secondPart = sc.next();
					if (sc.hasNext()) {
						String numText = sc.next();
						int nextNum = Integer.parseInt(numText) + 1;
						nextDistNo = String.format("%s-%s-%0" + numText.length() + "d", firstPart, secondPart, nextNum);
					} else {
						int nextNum = Integer.parseInt(secondPart) + 1;
						nextDistNo = String.format("%s-%0" + secondPart.length() + "d", firstPart, nextNum);
					}
				}

				java.sql.Timestamp created = new java.sql.Timestamp(System.currentTimeMillis());
				System.out.print("Enter Planned Release Date/Time (YYYY-MM-DD HH:MM:SS): ");
				java.sql.Timestamp planAt = java.sql.Timestamp.valueOf(input.nextLine().trim());
				if (planAt.before(created)) {
					System.out.println("Planned time cannot be earlier than creation time.");
					return;
				}

				System.out.print("Enter Remarks (or press Enter to skip): ");
				String remarks = input.nextLine().trim();
				if (remarks.isEmpty()) {
					remarks = null;
				}

				String ins1 = "INSERT INTO distributions (dist_no, req_no, created, planat, released, diststat, ackat, recvname, authref, ackref, remarks) ";
				String ins2 = "VALUES (?, ?, ?, ?, NULL, 'Planned', NULL, NULL, NULL, NULL, ?)";
				PreparedStatement insStmt = conn.prepareStatement(ins1 + ins2);
				insStmt.setString(1, nextDistNo);
				insStmt.setString(2, reqNo);
				insStmt.setTimestamp(3, created);
				insStmt.setTimestamp(4, planAt);
				insStmt.setString(5, remarks);
				insStmt.executeUpdate();

				System.out.println("Created Planned Distribution: " + nextDistNo + "\n");
			} catch (SQLException e) {
				e.printStackTrace();
			}

		} else if (chosenTable == 5) {
			String line1 = "SELECT d.dist_no, d.req_no, u.unitname, d.planat ";
			String line2 = "FROM   distributions d ";
			String line3 = "JOIN   requests r ON d.req_no = r.req_no ";
			String line4 = "JOIN   units u    ON r.unit_no = u.unit_no ";
			String line5 = "WHERE  d.diststat = 'Planned' ";
			String line6 = "ORDER BY d.created DESC, d.dist_no ASC";

			String finalStatement = line1 + line2 + line3 + line4 + line5 + line6;

			try {
				PreparedStatement statement = conn.prepareStatement(finalStatement);
				ResultSet result = statement.executeQuery();

				boolean hasDist = false;
				System.out.println("Dist No || Req No || Requesting Unit || Planned At\n");
				while (result.next()) {
					hasDist = true;
					System.out.println(result.getString(1) + " || " + result.getString(2)
							+ " || " + result.getString(3) + " || " + result.getString(4) + "\n");
				}

				if (!hasDist) {
					System.out.println("No Planned distributions available.");
					return;
				}

				System.out.print("Enter Planned Distribution No (DIST_NO): ");
				String distNo = input.nextLine().trim();

				PreparedStatement distStmt = conn.prepareStatement(
						"SELECT req_no FROM distributions WHERE dist_no = ? AND diststat = 'Planned'");
				distStmt.setString(1, distNo);
				ResultSet distRes = distStmt.executeQuery();
				if (!distRes.next()) {
					System.out.println("Invalid or non-Planned Distribution No.");
					return;
				}
				String reqNo = distRes.getString(1);

				String reqLine1 = "SELECT rl.line_no, i.itemcode, i.itemname, iu.unit, rl.apprqty, ";
				String reqLine2 = "       (rl.apprqty - COALESCE(SUM(CASE WHEN d.diststat <> 'Canceled' THEN dl.relqty ELSE 0 END), 0)) AS remaining ";
				String reqLine3 = "FROM   requestlines rl ";
				String reqLine4 = "JOIN   items i        ON rl.itemcode = i.itemcode ";
				String reqLine5 = "JOIN   items_units iu ON i.itemcode = iu.itemcode AND i.active_unit_entry = iu.entry_no ";
				String reqLine6 = "LEFT JOIN distriblines dl ON rl.req_no = dl.req_no AND rl.line_no = dl.reqline ";
				String reqLine7 = "LEFT JOIN distributions d ON dl.dist_no = d.dist_no ";
				String reqLine8 = "WHERE  rl.req_no = ? AND rl.linestat = 'Approved' ";
				String reqLine9 = "  AND  rl.line_no NOT IN (SELECT reqline FROM distriblines WHERE dist_no = ?) ";
				String reqLine10 = "GROUP BY rl.line_no, i.itemcode, i.itemname, iu.unit, rl.apprqty ";
				String reqLine11 = "HAVING remaining > 0 ORDER BY rl.line_no ASC";

				PreparedStatement linesStmt = conn.prepareStatement(
						reqLine1 + reqLine2 + reqLine3 + reqLine4 + reqLine5 + reqLine6 + reqLine7 + reqLine8 + reqLine9 + reqLine10 + reqLine11);
				linesStmt.setString(1, reqNo);
				linesStmt.setString(2, distNo);
				ResultSet linesRes = linesStmt.executeQuery();

				boolean hasLines = false;
				System.out.println("Req Line || Item Code || Item Name || Unit || Approved Qty || Remaining\n");
				while (linesRes.next()) {
					hasLines = true;
					System.out.println(linesRes.getInt(1) + " || " + linesRes.getString(2)
							+ " || " + linesRes.getString(3) + " || " + linesRes.getString(4)
							+ " || " + linesRes.getInt(5) + " || " + linesRes.getInt(6) + "\n");
				}

				if (!hasLines) {
					System.out.println("No eligible approved request lines remaining for " + distNo + ".");
					return;
				}

				System.out.print("Enter Request Line No (REQLINE): ");
				int reqLine = Integer.parseInt(input.nextLine().trim());

				PreparedStatement validLineStmt = conn.prepareStatement(
						"SELECT (rl.apprqty - COALESCE(SUM(CASE WHEN d.diststat <> 'Canceled' THEN dl.relqty ELSE 0 END), 0)) AS remaining " +
								"FROM requestlines rl " +
								"LEFT JOIN distriblines dl ON rl.req_no = dl.req_no AND rl.line_no = dl.reqline " +
								"LEFT JOIN distributions d ON dl.dist_no = d.dist_no " +
								"WHERE rl.req_no = ? AND rl.line_no = ? AND rl.linestat = 'Approved' " +
								"  AND rl.line_no NOT IN (SELECT reqline FROM distriblines WHERE dist_no = ?) " +
								"GROUP BY rl.apprqty " +
								"HAVING remaining > 0");
				validLineStmt.setString(1, reqNo);
				validLineStmt.setInt(2, reqLine);
				validLineStmt.setString(3, distNo);
				ResultSet validLineRes = validLineStmt.executeQuery();
				if (!validLineRes.next()) {
					System.out.println("Invalid or ineligible Request Line No for " + reqNo + ".");
					return;
				}
				int remaining = validLineRes.getInt(1);

				System.out.print("Enter Planned Quantity (1 to " + remaining + "): ");
				int planQty = Integer.parseInt(input.nextLine().trim());
				if (planQty <= 0 || planQty > remaining) {
					System.out.println("Planned quantity must be between 1 and " + remaining + ".");
					return;
				}

				PreparedStatement seqStmt = conn.prepareStatement(
						"SELECT COALESCE(MAX(line_no), 0) + 1 FROM distriblines WHERE dist_no = ?");
				seqStmt.setString(1, distNo);
				ResultSet seqRes = seqStmt.executeQuery();
				int nextLineNo = 1;
				if (seqRes.next()) {
					nextLineNo = seqRes.getInt(1);
				}

				System.out.print("Enter Remarks (or press Enter to skip): ");
				String remarks = input.nextLine().trim();
				if (remarks.isEmpty()) {
					remarks = null;
				}

				String ins1 = "INSERT INTO distriblines (dist_no, line_no, req_no, reqline, planqty, relqty, recvqty, remarks) ";
				String ins2 = "VALUES (?, ?, ?, ?, ?, 0, NULL, ?)";
				PreparedStatement insStmt = conn.prepareStatement(ins1 + ins2);
				insStmt.setString(1, distNo);
				insStmt.setInt(2, nextLineNo);
				insStmt.setString(3, reqNo);
				insStmt.setInt(4, reqLine);
				insStmt.setInt(5, planQty);
				insStmt.setString(6, remarks);
				insStmt.executeUpdate();

				System.out.println("Added Line #" + nextLineNo + " to Distribution " + distNo + "\n");
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}

	@Override
	public void ReadRecord(Connection conn, int chosenTable) {
		if (chosenTable == 6) {
			String line1 = "SELECT d.dist_no, d.req_no, u.unitname, d.created, d.planat, ";
			String line2 = "       d.released, d.diststat, d.ackat, d.recvname, d.authref, ";
			String line3 = "       d.ackref, d.remarks ";
			String line4 = "FROM   distributions d ";
			String line5 = "JOIN   requests r ON d.req_no = r.req_no ";
			String line6 = "JOIN   units u    ON r.unit_no = u.unit_no ";
			String line7 = "ORDER BY d.created DESC, d.dist_no ASC";

			String finalStatement = line1 + line2 + line3 + line4 + line5 + line6 + line7;

			try {
				PreparedStatement statement = conn.prepareStatement(finalStatement);
				ResultSet result = statement.executeQuery();

				System.out.println("Dist No || Req No || Requesting Unit || Created At || Planned At || Released At || State || Ack At || Received By || Auth Ref || Ack Ref || Remarks\n");
				while (result.next()) {
					String distNo = result.getString(1);
					String reqNo = result.getString(2);
					String unitName = result.getString(3);
					String created = result.getString(4);
					String planAt = result.getString(5);
					String released = result.getString(6) != null ? result.getString(6) : "N/A";
					String distStat = result.getString(7);
					String ackAt = result.getString(8) != null ? result.getString(8) : "N/A";
					String recvName = result.getString(9) != null ? result.getString(9) : "N/A";
					String authRef = result.getString(10) != null ? result.getString(10) : "N/A";
					String ackRef = result.getString(11) != null ? result.getString(11) : "N/A";
					String remarks = result.getString(12) != null ? result.getString(12) : "N/A";

					System.out.println(distNo + " || " + reqNo + " || " + unitName + " || " + created
							+ " || " + planAt + " || " + released + " || " + distStat
							+ " || " + ackAt + " || " + recvName + " || " + authRef
							+ " || " + ackRef + " || " + remarks + "\n");
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		} else if (chosenTable == 5) {
			String line1 = "SELECT dl.dist_no, dl.line_no, dl.reqline, i.itemcode, i.itemname, ";
			String line2 = "       iu.unit, dl.planqty, dl.relqty, dl.recvqty, dl.remarks ";
			String line3 = "FROM   distriblines dl ";
			String line4 = "JOIN   requestlines rl ON dl.req_no = rl.req_no AND dl.reqline = rl.line_no ";
			String line5 = "JOIN   items i         ON rl.itemcode = i.itemcode ";
			String line6 = "JOIN   items_units iu  ON i.itemcode = iu.itemcode AND i.active_unit_entry = iu.entry_no ";
			String line7 = "ORDER BY dl.dist_no ASC, dl.line_no ASC";

			String finalStatement = line1 + line2 + line3 + line4 + line5 + line6 + line7;

			try {
				PreparedStatement statement = conn.prepareStatement(finalStatement);
				ResultSet result = statement.executeQuery();

				System.out.println("Dist No || Line No || Req Line || Item Code || Item Name || Unit || Planned Qty || Released Qty || Received Qty || Remarks\n");
				while (result.next()) {
					String distNo = result.getString(1);
					int lineNo = result.getInt(2);
					int reqLine = result.getInt(3);
					String itemCode = result.getString(4);
					String itemName = result.getString(5);
					String unit = result.getString(6);
					int planQty = result.getInt(7);
					int relQty = result.getInt(8);
					Object recvObj = result.getObject(9);
					String recvQty = (recvObj != null) ? recvObj.toString() : "Unknown";
					String remarks = result.getString(10) != null ? result.getString(10) : "N/A";

					System.out.println(distNo + " || " + lineNo + " || " + reqLine + " || " + itemCode
							+ " || " + itemName + " || " + unit + " || " + planQty
							+ " || " + relQty + " || " + recvQty + " || " + remarks + "\n");
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}

	@Override
	public void UpdateRecord(Connection conn, int chosenTable) {
		Scanner input = new Scanner(System.in);

		if (chosenTable == 6) {
			String line1 = "SELECT d.dist_no, d.req_no, u.unitname, d.diststat, d.created, ";
			String line2 = "       d.planat, d.released, d.ackat, d.remarks ";
			String line3 = "FROM   distributions d ";
			String line4 = "JOIN   requests r ON d.req_no = r.req_no ";
			String line5 = "JOIN   units u    ON r.unit_no = u.unit_no ";
			String line6 = "ORDER BY d.created DESC, d.dist_no ASC";

			try {
				PreparedStatement statement = conn.prepareStatement(line1 + line2 + line3 + line4 + line5 + line6);
				ResultSet result = statement.executeQuery();

				System.out.println("Dist No || Req No || Requesting Unit || State || Created At || Planned At || Released At || Ack At || Remarks\n");
				while (result.next()) {
					String released = result.getString(7) != null ? result.getString(7) : "N/A";
					String ackAt = result.getString(8) != null ? result.getString(8) : "N/A";
					String remarks = result.getString(9) != null ? result.getString(9) : "N/A";
					System.out.println(result.getString(1) + " || " + result.getString(2)
							+ " || " + result.getString(3) + " || " + result.getString(4)
							+ " || " + result.getString(5) + " || " + result.getString(6)
							+ " || " + released + " || " + ackAt + " || " + remarks + "\n");
				}

				System.out.print("Enter Distribution No (DIST_NO) to update: ");
				String distNo = input.nextLine().trim();

				PreparedStatement fetchStmt = conn.prepareStatement(
						"SELECT req_no, diststat, created, planat, released, recvname, authref, ackref, remarks " +
								"FROM distributions WHERE dist_no = ?");
				fetchStmt.setString(1, distNo);
				ResultSet distRes = fetchStmt.executeQuery();
				if (!distRes.next()) {
					System.out.println("Distribution not found.");
					return;
				}

				String reqNo = distRes.getString(1);
				String distStat = distRes.getString(2);
				java.sql.Timestamp created = distRes.getTimestamp(3);
				java.sql.Timestamp currentPlanAt = distRes.getTimestamp(4);
				java.sql.Timestamp releasedAt = distRes.getTimestamp(5);
				String currentRecvName = distRes.getString(6);
				String currentAuthRef = distRes.getString(7);
				String currentAckRef = distRes.getString(8);
				String currentRemarks = distRes.getString(9);

				if (distStat.equals("Canceled")) {
					System.out.println("Canceled distributions cannot be updated.");
					return;
				} else if (distStat.equals("Planned")) {
					System.out.println("\n[1] Edit Planned Release Time / Remarks");
					System.out.println("[2] Record Actual Release (Planned -> Released)");
					System.out.println("[3] Cancel Planned Distribution");
					System.out.print("Enter choice: ");
					int action = Integer.parseInt(input.nextLine().trim());

					if (action == 1) {
						System.out.print("Enter new Planned Release Date/Time (YYYY-MM-DD HH:MM:SS, or Enter to keep): ");
						String planInput = input.nextLine().trim();
						java.sql.Timestamp newPlanAt = currentPlanAt;
						if (!planInput.isEmpty()) {
							newPlanAt = java.sql.Timestamp.valueOf(planInput);
							if (newPlanAt.before(created)) {
								System.out.println("Planned time cannot be earlier than creation time.");
								return;
							}
						}

						System.out.print("Enter new Remarks (or Enter to keep): ");
						String remInput = input.nextLine().trim();
						String newRemarks = remInput.isEmpty() ? currentRemarks : remInput;

						PreparedStatement updStmt = conn.prepareStatement(
								"UPDATE distributions SET planat = ?, remarks = ? WHERE dist_no = ?");
						updStmt.setTimestamp(1, newPlanAt);
						updStmt.setString(2, newRemarks);
						updStmt.setString(3, distNo);
						updStmt.executeUpdate();
						System.out.println("Updated Planned Distribution: " + distNo + "\n");

					} else if (action == 2) {
						String q1 = "SELECT dl.line_no, dl.reqline, i.itemcode, i.itemname, rl.apprqty, dl.planqty, dl.remarks ";
						String q2 = "FROM   distriblines dl ";
						String q3 = "JOIN   requestlines rl ON dl.req_no = rl.req_no AND dl.reqline = rl.line_no ";
						String q4 = "JOIN   items i         ON rl.itemcode = i.itemcode ";
						String q5 = "WHERE  dl.dist_no = ? ORDER BY dl.line_no ASC";

						PreparedStatement linesStmt = conn.prepareStatement(q1 + q2 + q3 + q4 + q5);
						linesStmt.setString(1, distNo);
						ResultSet linesRes = linesStmt.executeQuery();

						java.util.ArrayList<Integer> lineNos = new java.util.ArrayList<>();
						java.util.ArrayList<Integer> reqLines = new java.util.ArrayList<>();
						java.util.ArrayList<String> itemLabels = new java.util.ArrayList<>();
						java.util.ArrayList<Integer> apprQtys = new java.util.ArrayList<>();
						java.util.ArrayList<Integer> planQtys = new java.util.ArrayList<>();
						java.util.ArrayList<String> lineRemarksList = new java.util.ArrayList<>();

						while (linesRes.next()) {
							lineNos.add(linesRes.getInt(1));
							reqLines.add(linesRes.getInt(2));
							itemLabels.add(linesRes.getString(3) + " - " + linesRes.getString(4));
							apprQtys.add(linesRes.getInt(5));
							planQtys.add(linesRes.getInt(6));
							lineRemarksList.add(linesRes.getString(7));
						}

						if (lineNos.isEmpty()) {
							System.out.println("Cannot release a distribution with no release lines.");
							return;
						}

						System.out.print("Enter Actual Release Date/Time (YYYY-MM-DD HH:MM:SS): ");
						java.sql.Timestamp newReleased = java.sql.Timestamp.valueOf(input.nextLine().trim());
						if (newReleased.before(created)) {
							System.out.println("Actual release time cannot be earlier than creation time.");
							return;
						}

						conn.setAutoCommit(false);
						try {
							for (int idx = 0; idx < lineNos.size(); idx++) {
								int lNo = lineNos.get(idx);
								int rLine = reqLines.get(idx);
								int appr = apprQtys.get(idx);
								int plan = planQtys.get(idx);

								PreparedStatement ceilStmt = conn.prepareStatement(
										"SELECT COALESCE(SUM(dl.relqty), 0) " +
												"FROM distriblines dl JOIN distributions d ON dl.dist_no = d.dist_no " +
												"WHERE dl.req_no = ? AND dl.reqline = ? AND d.diststat <> 'Canceled' AND dl.dist_no <> ?");
								ceilStmt.setString(1, reqNo);
								ceilStmt.setInt(2, rLine);
								ceilStmt.setString(3, distNo);
								ResultSet ceilRes = ceilStmt.executeQuery();
								int alreadyReleased = 0;
								if (ceilRes.next()) {
									alreadyReleased = ceilRes.getInt(1);
								}

								int remainingAllowance = appr - alreadyReleased;
								int maxRel = Math.min(plan, remainingAllowance);
								if (maxRel < 0) {
									conn.rollback();
									conn.setAutoCommit(true);
									System.out.println("Approval ceiling exceeded for Request Line " + rLine + ".");
									return;
								}

								System.out.print("Line #" + lNo + " (" + itemLabels.get(idx) + ") | Planned: " + plan
										+ " | Max Allowed: " + maxRel + " -> Enter Actual Released Qty: ");
								int relQty = Integer.parseInt(input.nextLine().trim());
								if (relQty < 0 || relQty > maxRel) {
									conn.rollback();
									conn.setAutoCommit(true);
									System.out.println("Released quantity must be between 0 and " + maxRel + ".");
									return;
								}

								String lineRem = lineRemarksList.get(idx);
								if (relQty < plan) {
									System.out.print("Released below plan. Enter reason/remarks: ");
									String rInput = input.nextLine().trim();
									if (rInput.isEmpty()) {
										conn.rollback();
										conn.setAutoCommit(true);
										System.out.println("Remarks are required when releasing below planned quantity.");
										return;
									}
									lineRem = rInput;
								}

								PreparedStatement updLine = conn.prepareStatement(
										"UPDATE distriblines SET relqty = ?, remarks = ? WHERE dist_no = ? AND line_no = ?");
								updLine.setInt(1, relQty);
								updLine.setString(2, lineRem);
								updLine.setString(3, distNo);
								updLine.setInt(4, lNo);
								updLine.executeUpdate();
							}

							System.out.print("Enter Header Remarks (or Enter to keep): ");
							String hRem = input.nextLine().trim();
							String finalHeaderRem = hRem.isEmpty() ? currentRemarks : hRem;

							PreparedStatement updDist = conn.prepareStatement(
									"UPDATE distributions SET diststat = 'Released', released = ?, remarks = ? WHERE dist_no = ?");
							updDist.setTimestamp(1, newReleased);
							updDist.setString(2, finalHeaderRem);
							updDist.setString(3, distNo);
							updDist.executeUpdate();

							conn.commit();
							conn.setAutoCommit(true);
							System.out.println("Distribution " + distNo + " marked as Released.\n");
						} catch (Exception ex) {
							conn.rollback();
							conn.setAutoCommit(true);
							throw ex;
						}

					} else if (action == 3) {
						System.out.print("Confirm cancel Planned Distribution " + distNo + "? (y/n): ");
						String confirm = input.nextLine().trim();
						if (!confirm.equalsIgnoreCase("y")) {
							return;
						}

						System.out.print("Enter Cancellation Remarks (required): ");
						String cancelRem = input.nextLine().trim();
						if (cancelRem.isEmpty()) {
							System.out.println("Cancellation remarks are required.");
							return;
						}

						conn.setAutoCommit(false);
						try {
							PreparedStatement zeroLines = conn.prepareStatement(
									"UPDATE distriblines SET relqty = 0, recvqty = NULL WHERE dist_no = ?");
							zeroLines.setString(1, distNo);
							zeroLines.executeUpdate();

							PreparedStatement cancelDist = conn.prepareStatement(
									"UPDATE distributions SET diststat = 'Canceled', released = NULL, remarks = ? WHERE dist_no = ?");
							cancelDist.setString(1, cancelRem);
							cancelDist.setString(2, distNo);
							cancelDist.executeUpdate();

							conn.commit();
							conn.setAutoCommit(true);
							System.out.println("Distribution " + distNo + " has been Canceled.\n");
						} catch (Exception ex) {
							conn.rollback();
							conn.setAutoCommit(true);
							throw ex;
						}
					}

				} else if (distStat.equals("Released")) {
					System.out.println("\n[1] Record Recipient Acknowledgment (Released -> Acknowledged)");
					System.out.println("[2] Edit Header Remarks");
					System.out.print("Enter choice: ");
					int action = Integer.parseInt(input.nextLine().trim());

					if (action == 1) {
						System.out.print("Enter Acknowledgment Date/Time (YYYY-MM-DD HH:MM:SS): ");
						java.sql.Timestamp newAckAt = java.sql.Timestamp.valueOf(input.nextLine().trim());
						if (releasedAt != null && newAckAt.before(releasedAt)) {
							System.out.println("Acknowledgment time cannot be earlier than actual release time.");
							return;
						}

						System.out.print("Enter Receiving Person Name (RECVNAME): ");
						String recvName = input.nextLine().trim();
						System.out.print("Enter Authorization Reference (AUTHREF): ");
						String authRef = input.nextLine().trim();
						System.out.print("Enter Signed Acknowledgment Reference (ACKREF): ");
						String ackRef = input.nextLine().trim();

						if (recvName.isEmpty() || authRef.isEmpty() || ackRef.isEmpty()) {
							System.out.println("Recipient name, authorization reference, and acknowledgment reference are all required.");
							return;
						}

						String q1 = "SELECT dl.line_no, i.itemcode, i.itemname, dl.relqty, dl.remarks ";
						String q2 = "FROM   distriblines dl ";
						String q3 = "JOIN   requestlines rl ON dl.req_no = rl.req_no AND dl.reqline = rl.line_no ";
						String q4 = "JOIN   items i         ON rl.itemcode = i.itemcode ";
						String q5 = "WHERE  dl.dist_no = ? ORDER BY dl.line_no ASC";

						PreparedStatement linesStmt = conn.prepareStatement(q1 + q2 + q3 + q4 + q5);
						linesStmt.setString(1, distNo);
						ResultSet linesRes = linesStmt.executeQuery();

						java.util.ArrayList<Integer> lineNos = new java.util.ArrayList<>();
						java.util.ArrayList<String> itemLabels = new java.util.ArrayList<>();
						java.util.ArrayList<Integer> relQtys = new java.util.ArrayList<>();
						java.util.ArrayList<String> lineRemarksList = new java.util.ArrayList<>();

						while (linesRes.next()) {
							lineNos.add(linesRes.getInt(1));
							itemLabels.add(linesRes.getString(2) + " - " + linesRes.getString(3));
							relQtys.add(linesRes.getInt(4));
							lineRemarksList.add(linesRes.getString(5));
						}

						conn.setAutoCommit(false);
						try {
							for (int idx = 0; idx < lineNos.size(); idx++) {
								int lNo = lineNos.get(idx);
								int rel = relQtys.get(idx);

								System.out.print("Line #" + lNo + " (" + itemLabels.get(idx) + ") | Released: " + rel
										+ " -> Enter Acknowledged Received Qty (0 to " + rel + "): ");
								int recvQty = Integer.parseInt(input.nextLine().trim());
								if (recvQty < 0 || recvQty > rel) {
									conn.rollback();
									conn.setAutoCommit(true);
									System.out.println("Received quantity must be between 0 and " + rel + ".");
									return;
								}

								String lineRem = lineRemarksList.get(idx);
								if (recvQty < rel) {
									System.out.print("Received less than released. Enter discrepancy remarks: ");
									String dInput = input.nextLine().trim();
									if (dInput.isEmpty()) {
										conn.rollback();
										conn.setAutoCommit(true);
										System.out.println("Discrepancy remarks are required when received quantity is below released quantity.");
										return;
									}
									lineRem = dInput;
								}

								PreparedStatement updLine = conn.prepareStatement(
										"UPDATE distriblines SET recvqty = ?, remarks = ? WHERE dist_no = ? AND line_no = ?");
								updLine.setInt(1, recvQty);
								updLine.setString(2, lineRem);
								updLine.setString(3, distNo);
								updLine.setInt(4, lNo);
								updLine.executeUpdate();
							}

							System.out.print("Enter Header Remarks (or Enter to keep): ");
							String hRem = input.nextLine().trim();
							String finalHeaderRem = hRem.isEmpty() ? currentRemarks : hRem;

							PreparedStatement updDist = conn.prepareStatement(
									"UPDATE distributions SET diststat = 'Acknowledged', ackat = ?, recvname = ?, authref = ?, ackref = ?, remarks = ? WHERE dist_no = ?");
							updDist.setTimestamp(1, newAckAt);
							updDist.setString(2, recvName);
							updDist.setString(3, authRef);
							updDist.setString(4, ackRef);
							updDist.setString(5, finalHeaderRem);
							updDist.setString(6, distNo);
							updDist.executeUpdate();

							conn.commit();
							conn.setAutoCommit(true);
							System.out.println("Distribution " + distNo + " marked as Acknowledged.\n");
						} catch (Exception ex) {
							conn.rollback();
							conn.setAutoCommit(true);
							throw ex;
						}

					} else if (action == 2) {
						System.out.print("Enter new Remarks: ");
						String newRem = input.nextLine().trim();
						if (newRem.isEmpty()) {
							newRem = null;
						}
						PreparedStatement updStmt = conn.prepareStatement(
								"UPDATE distributions SET remarks = ? WHERE dist_no = ?");
						updStmt.setString(1, newRem);
						updStmt.setString(2, distNo);
						updStmt.executeUpdate();
						System.out.println("Updated Remarks for " + distNo + "\n");
					}

				} else if (distStat.equals("Acknowledged")) {
					System.out.print("Enter corrected Receiving Person Name (or Enter to keep '" + currentRecvName + "'): ");
					String rName = input.nextLine().trim();
					String finalRecv = rName.isEmpty() ? currentRecvName : rName;

					System.out.print("Enter corrected Authorization Reference (or Enter to keep '" + currentAuthRef + "'): ");
					String aRef = input.nextLine().trim();
					String finalAuth = aRef.isEmpty() ? currentAuthRef : aRef;

					System.out.print("Enter corrected Acknowledgment Reference (or Enter to keep '" + currentAckRef + "'): ");
					String kRef = input.nextLine().trim();
					String finalAck = kRef.isEmpty() ? currentAckRef : kRef;

					System.out.print("Enter corrected Remarks (or Enter to keep): ");
					String rem = input.nextLine().trim();
					String finalRem = rem.isEmpty() ? currentRemarks : rem;

					PreparedStatement updStmt = conn.prepareStatement(
							"UPDATE distributions SET recvname = ?, authref = ?, ackref = ?, remarks = ? WHERE dist_no = ?");
					updStmt.setString(1, finalRecv);
					updStmt.setString(2, finalAuth);
					updStmt.setString(3, finalAck);
					updStmt.setString(4, finalRem);
					updStmt.setString(5, distNo);
					updStmt.executeUpdate();
					System.out.println("Updated Acknowledged Distribution details for " + distNo + "\n");
				}

			} catch (Exception e) {
				e.printStackTrace();
			}

		} else if (chosenTable == 5) {
			String line1 = "SELECT dl.dist_no, dl.line_no, d.diststat, dl.reqline, i.itemcode, i.itemname, ";
			String line2 = "       iu.unit, dl.planqty, dl.relqty, dl.recvqty, dl.remarks ";
			String line3 = "FROM   distriblines dl ";
			String line4 = "JOIN   distributions d  ON dl.dist_no = d.dist_no ";
			String line5 = "JOIN   requestlines rl  ON dl.req_no = rl.req_no AND dl.reqline = rl.line_no ";
			String line6 = "JOIN   items i          ON rl.itemcode = i.itemcode ";
			String line7 = "JOIN   items_units iu   ON i.itemcode = iu.itemcode AND i.active_unit_entry = iu.entry_no ";
			String line8 = "ORDER BY dl.dist_no ASC, dl.line_no ASC";

			try {
				PreparedStatement statement = conn.prepareStatement(line1 + line2 + line3 + line4 + line5 + line6 + line7 + line8);
				ResultSet result = statement.executeQuery();

				System.out.println("Dist No || Line No || Dist State || Req Line || Item Code || Item Name || Unit || Planned || Released || Received || Remarks\n");
				while (result.next()) {
					Object recvObj = result.getObject(10);
					String recvQty = (recvObj != null) ? recvObj.toString() : "Unknown";
					String remarks = result.getString(11) != null ? result.getString(11) : "N/A";
					System.out.println(result.getString(1) + " || " + result.getInt(2)
							+ " || " + result.getString(3) + " || " + result.getInt(4)
							+ " || " + result.getString(5) + " || " + result.getString(6)
							+ " || " + result.getString(7) + " || " + result.getInt(8)
							+ " || " + result.getInt(9) + " || " + recvQty + " || " + remarks + "\n");
				}

				System.out.print("Enter Distribution No (DIST_NO): ");
				String distNo = input.nextLine().trim();
				System.out.print("Enter Line No (LINE_NO): ");
				int lineNo = Integer.parseInt(input.nextLine().trim());

				PreparedStatement checkStmt = conn.prepareStatement(
						"SELECT d.diststat, dl.req_no, dl.reqline, dl.planqty, dl.remarks " +
								"FROM distriblines dl JOIN distributions d ON dl.dist_no = d.dist_no " +
								"WHERE dl.dist_no = ? AND dl.line_no = ?");
				checkStmt.setString(1, distNo);
				checkStmt.setInt(2, lineNo);
				ResultSet checkRes = checkStmt.executeQuery();
				if (!checkRes.next()) {
					System.out.println("Distribution line not found.");
					return;
				}

				String distStat = checkRes.getString(1);
				String reqNo = checkRes.getString(2);
				int reqLine = checkRes.getInt(3);
				int currentPlanQty = checkRes.getInt(4);
				String currentRemarks = checkRes.getString(5);

				if (distStat.equals("Canceled")) {
					System.out.println("Cannot update lines of a Canceled distribution.");
					return;
				} else if (distStat.equals("Planned")) {
					PreparedStatement remStmt = conn.prepareStatement(
							"SELECT (rl.apprqty - COALESCE(SUM(CASE WHEN d.diststat <> 'Canceled' THEN dl.relqty ELSE 0 END), 0)) " +
									"FROM requestlines rl " +
									"LEFT JOIN distriblines dl ON rl.req_no = dl.req_no AND rl.line_no = dl.reqline " +
									"LEFT JOIN distributions d ON dl.dist_no = d.dist_no " +
									"WHERE rl.req_no = ? AND rl.line_no = ? " +
									"GROUP BY rl.apprqty");
					remStmt.setString(1, reqNo);
					remStmt.setInt(2, reqLine);
					ResultSet remRes = remStmt.executeQuery();
					int remaining = currentPlanQty;
					if (remRes.next()) {
						remaining = remRes.getInt(1);
					}

					System.out.print("Enter new Planned Quantity (1 to " + remaining + ", or Enter to keep " + currentPlanQty + "): ");
					String planInput = input.nextLine().trim();
					int newPlanQty = currentPlanQty;
					if (!planInput.isEmpty()) {
						newPlanQty = Integer.parseInt(planInput);
						if (newPlanQty <= 0 || newPlanQty > remaining) {
							System.out.println("Planned quantity must be between 1 and " + remaining + ".");
							return;
						}
					}

					System.out.print("Enter new Remarks (or Enter to keep): ");
					String remInput = input.nextLine().trim();
					String newRemarks = remInput.isEmpty() ? currentRemarks : remInput;

					PreparedStatement updStmt = conn.prepareStatement(
							"UPDATE distriblines SET planqty = ?, remarks = ? WHERE dist_no = ? AND line_no = ?");
					updStmt.setInt(1, newPlanQty);
					updStmt.setString(2, newRemarks);
					updStmt.setString(3, distNo);
					updStmt.setInt(4, lineNo);
					updStmt.executeUpdate();
					System.out.println("Updated Planned Line #" + lineNo + " on " + distNo + "\n");
				} else {
					System.out.println("Quantities are locked once Released or Acknowledged. Only Remarks can be updated.");
					System.out.print("Enter new Remarks: ");
					String remInput = input.nextLine().trim();
					String newRemarks = remInput.isEmpty() ? null : remInput;

					PreparedStatement updStmt = conn.prepareStatement(
							"UPDATE distriblines SET remarks = ? WHERE dist_no = ? AND line_no = ?");
					updStmt.setString(1, newRemarks);
					updStmt.setString(2, distNo);
					updStmt.setInt(3, lineNo);
					updStmt.executeUpdate();
					System.out.println("Updated Remarks for Line #" + lineNo + " on " + distNo + "\n");
				}

			} catch (Exception e) {
				e.printStackTrace();
			}
		}
	}

	@Override
	public void DeleteRecord(Connection conn, int chosenTable) {
		Scanner input = new Scanner(System.in);

		if (chosenTable == 6) {
			String line1 = "SELECT d.dist_no, d.req_no, u.unitname, d.diststat, d.created, ";
			String line2 = "       d.planat, COUNT(dl.line_no) AS line_count ";
			String line3 = "FROM   distributions d ";
			String line4 = "JOIN   requests r ON d.req_no = r.req_no ";
			String line5 = "JOIN   units u    ON r.unit_no = u.unit_no ";
			String line6 = "LEFT JOIN distriblines dl ON d.dist_no = dl.dist_no ";
			String line7 = "WHERE  d.diststat = 'Planned' ";
			String line8 = "GROUP BY d.dist_no, d.req_no, u.unitname, d.diststat, d.created, d.planat ";
			String line9 = "ORDER BY d.created DESC, d.dist_no ASC";

			try {
				PreparedStatement statement = conn.prepareStatement(line1 + line2 + line3 + line4 + line5 + line6 + line7 + line8 + line9);
				ResultSet result = statement.executeQuery();

				boolean hasDist = false;
				System.out.println("Dist No || Req No || Requesting Unit || State || Created At || Planned At || Line Count\n");
				while (result.next()) {
					hasDist = true;
					System.out.println(result.getString(1) + " || " + result.getString(2)
							+ " || " + result.getString(3) + " || " + result.getString(4)
							+ " || " + result.getString(5) + " || " + result.getString(6)
							+ " || " + result.getInt(7) + "\n");
				}

				if (!hasDist) {
					System.out.println("No unissued Planned distributions available for deletion.");
					return;
				}

				System.out.print("Enter Planned Distribution No (DIST_NO) to delete: ");
				String distNo = input.nextLine().trim();

				PreparedStatement checkStmt = conn.prepareStatement(
						"SELECT d.diststat, d.released, d.ackat, COUNT(dl.line_no), COALESCE(SUM(dl.relqty), 0) " +
								"FROM distributions d LEFT JOIN distriblines dl ON d.dist_no = dl.dist_no " +
								"WHERE d.dist_no = ? GROUP BY d.diststat, d.released, d.ackat");
				checkStmt.setString(1, distNo);
				ResultSet checkRes = checkStmt.executeQuery();
				if (!checkRes.next()) {
					System.out.println("Distribution not found.");
					return;
				}

				String distStat = checkRes.getString(1);
				java.sql.Timestamp released = checkRes.getTimestamp(2);
				java.sql.Timestamp ackAt = checkRes.getTimestamp(3);
				int lineCount = checkRes.getInt(4);
				int totalRel = checkRes.getInt(5);

				if (!distStat.equals("Planned") || released != null || ackAt != null || totalRel > 0) {
					System.out.println("Only unissued Planned distributions without release or acknowledgment history can be deleted.");
					return;
				}

				if (lineCount > 0) {
					System.out.println("Cannot delete " + distNo + " while it still has " + lineCount + " release line(s). Delete its lines first.");
					return;
				}

				System.out.print("Confirm permanent deletion of Planned Distribution " + distNo + "? (y/n): ");
				String confirm = input.nextLine().trim();
				if (!confirm.equalsIgnoreCase("y")) {
					System.out.println("Deletion canceled.");
					return;
				}

				PreparedStatement delStmt = conn.prepareStatement(
						"DELETE FROM distributions WHERE dist_no = ? AND diststat = 'Planned'");
				delStmt.setString(1, distNo);
				int rows = delStmt.executeUpdate();
				if (rows > 0) {
					System.out.println("Deleted Planned Distribution: " + distNo + "\n");
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}

		} else if (chosenTable == 5) {
			String line1 = "SELECT dl.dist_no, dl.line_no, d.diststat, dl.reqline, i.itemcode, i.itemname, ";
			String line2 = "       iu.unit, dl.planqty, dl.relqty, dl.remarks ";
			String line3 = "FROM   distriblines dl ";
			String line4 = "JOIN   distributions d  ON dl.dist_no = d.dist_no ";
			String line5 = "JOIN   requestlines rl  ON dl.req_no = rl.req_no AND dl.reqline = rl.line_no ";
			String line6 = "JOIN   items i          ON rl.itemcode = i.itemcode ";
			String line7 = "JOIN   items_units iu   ON i.itemcode = iu.itemcode AND i.active_unit_entry = iu.entry_no ";
			String line8 = "WHERE  d.diststat = 'Planned' AND dl.relqty = 0 AND dl.recvqty IS NULL ";
			String line9 = "ORDER BY dl.dist_no ASC, dl.line_no ASC";

			try {
				PreparedStatement statement = conn.prepareStatement(line1 + line2 + line3 + line4 + line5 + line6 + line7 + line8 + line9);
				ResultSet result = statement.executeQuery();

				boolean hasLines = false;
				System.out.println("Dist No || Line No || Dist State || Req Line || Item Code || Item Name || Unit || Planned Qty || Released Qty || Remarks\n");
				while (result.next()) {
					hasLines = true;
					String remarks = result.getString(10) != null ? result.getString(10) : "N/A";
					System.out.println(result.getString(1) + " || " + result.getInt(2)
							+ " || " + result.getString(3) + " || " + result.getInt(4)
							+ " || " + result.getString(5) + " || " + result.getString(6)
							+ " || " + result.getString(7) + " || " + result.getInt(8)
							+ " || " + result.getInt(9) + " || " + remarks + "\n");
				}

				if (!hasLines) {
					System.out.println("No unissued distribution lines available for deletion.");
					return;
				}

				System.out.print("Enter Distribution No (DIST_NO): ");
				String distNo = input.nextLine().trim();
				System.out.print("Enter Line No (LINE_NO) to delete: ");
				int lineNo = Integer.parseInt(input.nextLine().trim());

				PreparedStatement checkStmt = conn.prepareStatement(
						"SELECT d.diststat, d.released, d.ackat, dl.relqty, dl.recvqty " +
								"FROM distriblines dl JOIN distributions d ON dl.dist_no = d.dist_no " +
								"WHERE dl.dist_no = ? AND dl.line_no = ?");
				checkStmt.setString(1, distNo);
				checkStmt.setInt(2, lineNo);
				ResultSet checkRes = checkStmt.executeQuery();
				if (!checkRes.next()) {
					System.out.println("Distribution line not found.");
					return;
				}

				String distStat = checkRes.getString(1);
				java.sql.Timestamp released = checkRes.getTimestamp(2);
				java.sql.Timestamp ackAt = checkRes.getTimestamp(3);
				int relQty = checkRes.getInt(4);
				Object recvQty = checkRes.getObject(5);

				if (!distStat.equals("Planned") || released != null || ackAt != null || relQty > 0 || recvQty != null) {
					System.out.println("Only unissued lines on a Planned distribution without release or receipt history can be deleted.");
					return;
				}

				System.out.print("Confirm permanent deletion of Line #" + lineNo + " from Distribution " + distNo + "? (y/n): ");
				String confirm = input.nextLine().trim();
				if (!confirm.equalsIgnoreCase("y")) {
					System.out.println("Deletion canceled.");
					return;
				}

				PreparedStatement delStmt = conn.prepareStatement(
						"DELETE FROM distriblines WHERE dist_no = ? AND line_no = ?");
				delStmt.setString(1, distNo);
				delStmt.setInt(2, lineNo);
				int rows = delStmt.executeUpdate();
				if (rows > 0) {
					System.out.println("Deleted Line #" + lineNo + " from Distribution " + distNo + "\n");
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}

	@Override
	public void SearchRecord(Connection conn, int chosenTable) {
		Scanner input = new Scanner(System.in);

		if (chosenTable == 6) {
			try {
				System.out.print("Filter by Distribution No (or press Enter for all): ");
				String distFilter = input.nextLine().trim();

				System.out.print("Filter by Request No (or press Enter for all): ");
				String reqFilter = input.nextLine().trim();

				System.out.print("Filter by Requesting Unit Code or Name (or press Enter for all): ");
				String unitFilter = input.nextLine().trim();

				System.out.println("Filter by State:");
				System.out.println("[0] All");
				System.out.println("[1] Planned");
				System.out.println("[2] Released");
				System.out.println("[3] Acknowledged");
				System.out.println("[4] Canceled");
				System.out.print("Enter choice: ");
				String stateChoice = input.nextLine().trim();
				String stateFilter = "";
				if (stateChoice.equals("1")) {
					stateFilter = "Planned";
				} else if (stateChoice.equals("2")) {
					stateFilter = "Released";
				} else if (stateChoice.equals("3")) {
					stateFilter = "Acknowledged";
				} else if (stateChoice.equals("4")) {
					stateFilter = "Canceled";
				} else if (!stateChoice.isEmpty() && !stateChoice.equals("0")) {
					System.out.println("Invalid state choice.");
					return;
				}

				System.out.println("Filter by Date Range Basis:");
				System.out.println("[0] None");
				System.out.println("[1] Created At");
				System.out.println("[2] Planned At");
				System.out.println("[3] Released At");
				System.out.println("[4] Acknowledged At");
				System.out.print("Enter choice: ");
				String basisChoice = input.nextLine().trim();
				String dateColumn = null;
				if (basisChoice.equals("1")) {
					dateColumn = "d.created";
				} else if (basisChoice.equals("2")) {
					dateColumn = "d.planat";
				} else if (basisChoice.equals("3")) {
					dateColumn = "d.released";
				} else if (basisChoice.equals("4")) {
					dateColumn = "d.ackat";
				} else if (!basisChoice.isEmpty() && !basisChoice.equals("0")) {
					System.out.println("Invalid date basis choice.");
					return;
				}

				java.sql.Timestamp startTs = null;
				java.sql.Timestamp endExclusiveTs = null;
				if (dateColumn != null) {
					System.out.print("Enter Start Date (YYYY-MM-DD): ");
					String startStr = input.nextLine().trim();
					System.out.print("Enter End Date (YYYY-MM-DD): ");
					String endStr = input.nextLine().trim();

					java.time.LocalDate startDate = java.time.LocalDate.parse(startStr);
					java.time.LocalDate endDate = java.time.LocalDate.parse(endStr);
					if (startDate.isAfter(endDate)) {
						System.out.println("Start date cannot be later than end date.");
						return;
					}
					startTs = java.sql.Timestamp.valueOf(startDate.atStartOfDay());
					endExclusiveTs = java.sql.Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());
				}

				String line1 = "SELECT d.dist_no, d.req_no, u.unit_no, u.unitname, d.created, ";
				String line2 = "       d.planat, d.released, d.ackat, d.diststat ";
				String line3 = "FROM   distributions d ";
				String line4 = "JOIN   requests r ON d.req_no = r.req_no ";
				String line5 = "JOIN   units u    ON r.unit_no = u.unit_no ";
				String line6 = "WHERE  (? = '' OR d.dist_no LIKE ?) ";
				String line7 = "  AND  (? = '' OR d.req_no LIKE ?) ";
				String line8 = "  AND  (? = '' OR u.unit_no LIKE ? OR u.unitname LIKE ?) ";
				String line9 = "  AND  (? = '' OR d.diststat = ?) ";
				String dateClause = (dateColumn != null) ? ("  AND  " + dateColumn + " >= ? AND " + dateColumn + " < ? ") : "";
				String line10 = "ORDER BY d.created DESC, d.dist_no ASC";

				PreparedStatement statement = conn.prepareStatement(
						line1 + line2 + line3 + line4 + line5 + line6 + line7 + line8 + line9 + dateClause + line10);
				statement.setString(1, distFilter);
				statement.setString(2, "%" + distFilter + "%");
				statement.setString(3, reqFilter);
				statement.setString(4, "%" + reqFilter + "%");
				statement.setString(5, unitFilter);
				statement.setString(6, "%" + unitFilter + "%");
				statement.setString(7, "%" + unitFilter + "%");
				statement.setString(8, stateFilter);
				statement.setString(9, stateFilter);
				if (dateColumn != null) {
					statement.setTimestamp(10, startTs);
					statement.setTimestamp(11, endExclusiveTs);
				}

				ResultSet result = statement.executeQuery();

				boolean hasResults = false;
				System.out.println("\nDist No || Req No || Requesting Unit || Created At || Planned At || Released At || Ack At || State\n");
				while (result.next()) {
					hasResults = true;
					String released = result.getString(7) != null ? result.getString(7) : "N/A";
					String ackAt = result.getString(8) != null ? result.getString(8) : "N/A";
					System.out.println(result.getString(1) + " || " + result.getString(2)
							+ " || " + result.getString(3) + " - " + result.getString(4)
							+ " || " + result.getString(5) + " || " + result.getString(6)
							+ " || " + released + " || " + ackAt + " || " + result.getString(9) + "\n");
				}

				if (!hasResults) {
					System.out.println("No distributions matched your search criteria.\n");
					return;
				}

				System.out.print("Enter Distribution No to inspect full details (or press Enter to return): ");
				String selectedDist = input.nextLine().trim();
				if (!selectedDist.isEmpty()) {
					String h1 = "SELECT d.dist_no, d.req_no, u.unit_no, u.unitname, d.created, d.planat, ";
					String h2 = "       d.released, d.diststat, d.ackat, d.recvname, d.authref, d.ackref, d.remarks ";
					String h3 = "FROM   distributions d ";
					String h4 = "JOIN   requests r ON d.req_no = r.req_no ";
					String h5 = "JOIN   units u    ON r.unit_no = u.unit_no ";
					String h6 = "WHERE  d.dist_no = ?";

					PreparedStatement hStmt = conn.prepareStatement(h1 + h2 + h3 + h4 + h5 + h6);
					hStmt.setString(1, selectedDist);
					ResultSet hRes = hStmt.executeQuery();
					if (!hRes.next()) {
						System.out.println("Distribution not found.\n");
						return;
					}

					String released = hRes.getString(7) != null ? hRes.getString(7) : "N/A";
					String ackAt = hRes.getString(9) != null ? hRes.getString(9) : "N/A";
					String recvName = hRes.getString(10) != null ? hRes.getString(10) : "N/A";
					String authRef = hRes.getString(11) != null ? hRes.getString(11) : "N/A";
					String ackRef = hRes.getString(12) != null ? hRes.getString(12) : "N/A";
					String remarks = hRes.getString(13) != null ? hRes.getString(13) : "N/A";

					System.out.println("\nDist No || Req No || Requesting Unit || Created At || Planned At || Released At || State || Ack At || Received By || Auth Ref || Ack Ref || Remarks\n");
					System.out.println(hRes.getString(1) + " || " + hRes.getString(2)
							+ " || " + hRes.getString(3) + " - " + hRes.getString(4)
							+ " || " + hRes.getString(5) + " || " + hRes.getString(6)
							+ " || " + released + " || " + hRes.getString(8)
							+ " || " + ackAt + " || " + recvName + " || " + authRef
							+ " || " + ackRef + " || " + remarks + "\n");

					String l1 = "SELECT dl.line_no, dl.reqline, i.itemcode, i.itemname, iu.unit, ";
					String l2 = "       dl.planqty, dl.relqty, dl.recvqty, dl.remarks ";
					String l3 = "FROM   distriblines dl ";
					String l4 = "JOIN   requestlines rl ON dl.req_no = rl.req_no AND dl.reqline = rl.line_no ";
					String l5 = "JOIN   items i         ON rl.itemcode = i.itemcode ";
					String l6 = "JOIN   items_units iu  ON i.itemcode = iu.itemcode AND i.active_unit_entry = iu.entry_no ";
					String l7 = "WHERE  dl.dist_no = ? ORDER BY dl.line_no ASC";

					PreparedStatement lStmt = conn.prepareStatement(l1 + l2 + l3 + l4 + l5 + l6 + l7);
					lStmt.setString(1, selectedDist);
					ResultSet lRes = lStmt.executeQuery();

					System.out.println("Line No || Req Line || Item Code || Item Name || Unit || Planned Qty || Released Qty || Received Qty || Remarks\n");
					boolean hasLines = false;
					while (lRes.next()) {
						hasLines = true;
						Object recvObj = lRes.getObject(8);
						String recvQty = (recvObj != null) ? recvObj.toString() : "Unknown";
						String lineRem = lRes.getString(9) != null ? lRes.getString(9) : "N/A";
						System.out.println(lRes.getInt(1) + " || " + lRes.getInt(2)
								+ " || " + lRes.getString(3) + " || " + lRes.getString(4)
								+ " || " + lRes.getString(5) + " || " + lRes.getInt(6)
								+ " || " + lRes.getInt(7) + " || " + recvQty + " || " + lineRem + "\n");
					}
					if (!hasLines) {
						System.out.println("No release lines recorded for this distribution.\n");
					}
				}
			} catch (java.time.format.DateTimeParseException e) {
				System.out.println("Invalid date format. Use YYYY-MM-DD.\n");
			} catch (SQLException e) {
				e.printStackTrace();
			}

		} else if (chosenTable == 5) {
			try {
				System.out.print("Filter by Distribution No (or press Enter for all): ");
				String distFilter = input.nextLine().trim();

				System.out.print("Filter by Request No (or press Enter for all): ");
				String reqFilter = input.nextLine().trim();

				System.out.print("Filter by Item Code or Name (or press Enter for all): ");
				String itemFilter = input.nextLine().trim();

				String line1 = "SELECT dl.dist_no, dl.line_no, dl.reqline, i.itemcode, i.itemname, ";
				String line2 = "       iu.unit, dl.planqty, dl.relqty, dl.recvqty, dl.remarks ";
				String line3 = "FROM   distriblines dl ";
				String line4 = "JOIN   requestlines rl ON dl.req_no = rl.req_no AND dl.reqline = rl.line_no ";
				String line5 = "JOIN   items i         ON rl.itemcode = i.itemcode ";
				String line6 = "JOIN   items_units iu  ON i.itemcode = iu.itemcode AND i.active_unit_entry = iu.entry_no ";
				String line7 = "WHERE  (? = '' OR dl.dist_no LIKE ?) ";
				String line8 = "  AND  (? = '' OR dl.req_no LIKE ?) ";
				String line9 = "  AND  (? = '' OR i.itemcode LIKE ? OR i.itemname LIKE ?) ";
				String line10 = "ORDER BY dl.dist_no ASC, dl.line_no ASC";

				PreparedStatement statement = conn.prepareStatement(
						line1 + line2 + line3 + line4 + line5 + line6 + line7 + line8 + line9 + line10);
				statement.setString(1, distFilter);
				statement.setString(2, "%" + distFilter + "%");
				statement.setString(3, reqFilter);
				statement.setString(4, "%" + reqFilter + "%");
				statement.setString(5, itemFilter);
				statement.setString(6, "%" + itemFilter + "%");
				statement.setString(7, "%" + itemFilter + "%");

				ResultSet result = statement.executeQuery();

				boolean hasResults = false;
				System.out.println("\nDist No || Line No || Req Line || Item Code || Item Name || Unit || Planned Qty || Released Qty || Received Qty || Remarks\n");
				while (result.next()) {
					hasResults = true;
					Object recvObj = result.getObject(9);
					String recvQty = (recvObj != null) ? recvObj.toString() : "Unknown";
					String remarks = result.getString(10) != null ? result.getString(10) : "N/A";
					System.out.println(result.getString(1) + " || " + result.getInt(2)
							+ " || " + result.getInt(3) + " || " + result.getString(4)
							+ " || " + result.getString(5) + " || " + result.getString(6)
							+ " || " + result.getInt(7) + " || " + result.getInt(8)
							+ " || " + recvQty + " || " + remarks + "\n");
				}

				if (!hasResults) {
					System.out.println("No distribution lines matched your search criteria.\n");
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}

	@Override
	public void MySQLReport(Connection conn) {
		Scanner input = new Scanner(System.in);

		try {
			System.out.print("Enter Inclusive Start Acknowledgment Date (YYYY-MM-DD): ");
			String startStr = input.nextLine().trim();
			System.out.print("Enter Inclusive End Acknowledgment Date (YYYY-MM-DD): ");
			String endStr = input.nextLine().trim();

			java.time.LocalDate startDate = java.time.LocalDate.parse(startStr);
			java.time.LocalDate endDate = java.time.LocalDate.parse(endStr);
			if (startDate.isAfter(endDate)) {
				System.out.println("Start date cannot be later than end date.\n");
				return;
			}

			java.sql.Timestamp startTs = java.sql.Timestamp.valueOf(startDate.atStartOfDay());
			java.sql.Timestamp endExclusiveTs = java.sql.Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());

			System.out.print("Optional Item Code or Name (or press Enter for All): ");
			String itemFilter = input.nextLine().trim();

			System.out.println("Optional Category:");
			System.out.println("[0] All");
			System.out.println("[1] FoodPack");
			System.out.println("[2] Hygiene");
			System.out.println("[3] Bedding");
			System.out.println("[4] Clothing");
			System.out.println("[5] Household");
			System.out.print("Enter choice: ");
			String catChoice = input.nextLine().trim();
			String catFilter = "";
			if (catChoice.equals("1")) {
				catFilter = "FoodPack";
			} else if (catChoice.equals("2")) {
				catFilter = "Hygiene";
			} else if (catChoice.equals("3")) {
				catFilter = "Bedding";
			} else if (catChoice.equals("4")) {
				catFilter = "Clothing";
			} else if (catChoice.equals("5")) {
				catFilter = "Household";
			} else if (!catChoice.isEmpty() && !catChoice.equals("0")) {
				System.out.println("Invalid category choice.\n");
				return;
			}

			System.out.print("Optional Requesting Unit Code or Name (or press Enter for All): ");
			String unitFilter = input.nextLine().trim();

			System.out.print("Minimum Received Quantity (nonnegative integer, default 0): ");
			String minInput = input.nextLine().trim();
			int minReceived = 0;
			if (!minInput.isEmpty()) {
				minReceived = Integer.parseInt(minInput);
				if (minReceived < 0) {
					System.out.println("Minimum received quantity must be a nonnegative whole number.\n");
					return;
				}
			}

			System.out.println("\n=======================================================");
			System.out.println("Report Title    : Report 4: Acknowledged Aid by Item");
			System.out.println("Owner           : Member 4");
			System.out.println("Inclusive Dates : " + startDate + " to " + endDate);
			System.out.println("Date Basis      : Acknowledgment Time (ACKAT)");
			System.out.println("Item Filter     : " + (itemFilter.isEmpty() ? "All" : itemFilter));
			System.out.println("Category Filter : " + (catFilter.isEmpty() ? "All" : catFilter));
			System.out.println("Unit Filter     : " + (unitFilter.isEmpty() ? "All" : unitFilter));
			System.out.println("Min Received Qty: " + minReceived);
			System.out.println("=======================================================\n");

			String line1 = "SELECT i.itemcode, i.itemname, iu.unit, ";
			String line2 = "       COUNT(dl.line_no) AS ack_line_count, ";
			String line3 = "       SUM(dl.relqty) AS total_released, ";
			String line4 = "       SUM(dl.recvqty) AS total_received, ";
			String line5 = "       (SUM(dl.relqty) - SUM(dl.recvqty)) AS discrepancy ";
			String line6 = "FROM   distributions d ";
			String line7 = "JOIN   distriblines dl ON d.dist_no = dl.dist_no ";
			String line8 = "JOIN   requestlines rl ON dl.req_no = rl.req_no AND dl.reqline = rl.line_no ";
			String line9 = "JOIN   items i         ON rl.itemcode = i.itemcode ";
			String line10 = "JOIN   items_units iu  ON i.itemcode = iu.itemcode AND i.active_unit_entry = iu.entry_no ";
			String line11 = "JOIN   requests r      ON d.req_no = r.req_no ";
			String line12 = "JOIN   units u         ON r.unit_no = u.unit_no ";
			String line13 = "WHERE  d.diststat = 'Acknowledged' ";
			String line14 = "  AND  d.ackat >= ? AND d.ackat < ? ";
			String line15 = "  AND  (? = '' OR i.itemcode LIKE ? OR i.itemname LIKE ?) ";
			String line16 = "  AND  (? = '' OR i.category = ?) ";
			String line17 = "  AND  (? = '' OR u.unit_no LIKE ? OR u.unitname LIKE ?) ";
			String line18 = "GROUP BY i.itemcode, i.itemname, iu.unit ";
			String line19 = "HAVING SUM(dl.recvqty) >= ? ";
			String line20 = "ORDER BY total_received DESC, i.itemcode ASC";

			PreparedStatement statement = conn.prepareStatement(
					line1 + line2 + line3 + line4 + line5 + line6 + line7 + line8 + line9 + line10
							+ line11 + line12 + line13 + line14 + line15 + line16 + line17 + line18 + line19 + line20);
			statement.setTimestamp(1, startTs);
			statement.setTimestamp(2, endExclusiveTs);
			statement.setString(3, itemFilter);
			statement.setString(4, "%" + itemFilter + "%");
			statement.setString(5, "%" + itemFilter + "%");
			statement.setString(6, catFilter);
			statement.setString(7, catFilter);
			statement.setString(8, unitFilter);
			statement.setString(9, "%" + unitFilter + "%");
			statement.setString(10, "%" + unitFilter + "%");
			statement.setInt(11, minReceived);

			ResultSet result = statement.executeQuery();

			boolean hasRows = false;
			System.out.println("Item Code || Item Name || Unit || Ack Lines || Released Qty || Received Qty || Released - Received\n");
			while (result.next()) {
				hasRows = true;
				System.out.println(result.getString(1) + " || " + result.getString(2)
						+ " || " + result.getString(3) + " || " + result.getInt(4)
						+ " || " + result.getInt(5) + " || " + result.getInt(6)
						+ " || " + result.getInt(7) + "\n");
			}

			if (!hasRows) {
				System.out.println("No acknowledged aid records matched the selected period and filters.\n");
			}
		} catch (java.time.format.DateTimeParseException e) {
			System.out.println("Invalid date format. Use YYYY-MM-DD.\n");
		} catch (NumberFormatException e) {
			System.out.println("Minimum received quantity must be a valid integer.\n");
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}

}
