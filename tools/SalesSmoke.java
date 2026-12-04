import java.nio.file.*;
public class SalesSmoke {
 public static void main(String[] args)throws Exception {
   var verify=dao.DatabaseManager.class.getDeclaredMethod("verifyPassword",char[].class,String.class);verify.setAccessible(true);
   var text=Files.readString(Path.of(args[0]));var matcher=java.util.regex.Pattern.compile("pbkdf2_sha256\\$[^']+").matcher(text);int count=0;
   while(matcher.find()){String hash=matcher.group();if(!(boolean)verify.invoke(null,"DemoOnly!2026".toCharArray(),hash)||(boolean)verify.invoke(null,"wrong".toCharArray(),hash))throw new AssertionError("Invalid demo hash");count++;}
   if(count!=3)throw new AssertionError("Unexpected account count");System.out.println("PASS: all 3 demo password hashes verify in Java and reject incorrect passwords");
   var hashMethod=dao.DatabaseManager.class.getDeclaredMethod("hashPassword",char[].class);hashMethod.setAccessible(true);
   char[] newPw="NewCustomer!2026".toCharArray();String h1=(String)hashMethod.invoke(null,(Object)newPw),h2=(String)hashMethod.invoke(null,(Object)newPw);
   if(h1.equals(h2)||!(boolean)verify.invoke(null,newPw,h1)||(boolean)verify.invoke(null,"wrong".toCharArray(),h1))throw new AssertionError("New registration hash verification failed");
   java.util.Arrays.fill(newPw,'\0');System.out.println("PASS: new registration passwords use random salts and verify correctly");
   var pdf=view.MainFrame.class.getDeclaredMethod("writeSimplePdf",Path.class,String.class);pdf.setAccessible(true);pdf.invoke(null,Path.of("/tmp/sales-invoice-test.pdf"),"Order #123\nCustomer (example)\n"+"Test line\n".repeat(95)+"Total: $95.00");System.out.println("PASS: invoice PDF generated (multi-page)");
   javax.swing.SwingUtilities.invokeAndWait(()->{var f=new view.MainFrame(new controller.SalesController(new dao.DatabaseManager()));f.setVisible(true);if(!f.isShowing())throw new AssertionError();try{for(String field:new String[]{"products","cart","history"}){var fld=view.MainFrame.class.getDeclaredField(field);fld.setAccessible(true);var table=(javax.swing.JTable)fld.get(f);var tm=(javax.swing.table.DefaultTableModel)table.getModel();tm.addRow(new Object[tm.getColumnCount()]);for(int col=0;col<tm.getColumnCount();col++)if(table.isCellEditable(0,col))throw new AssertionError("Editable table: "+field);}
   var reg=view.MainFrame.class.getDeclaredMethod("showRegistration");reg.setAccessible(true);reg.invoke(f);var field=view.MainFrame.class.getDeclaredField("registerUsername");field.setAccessible(true);if(!((javax.swing.JTextField)field.get(f)).isShowing())throw new AssertionError("Registration card not visible");}catch(ReflectiveOperationException e){throw new AssertionError(e);}finally{f.dispose();}});System.out.println("PASS: Swing opens registration card; all three tables are read-only");
 }
}
