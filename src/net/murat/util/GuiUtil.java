package net.murat.util;

import java.awt.Component;
import java.awt.KeyboardFocusManager;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class GuiUtil {
  
  /**
   * Shows an input dialog and automatically restores focus to whichever
   * textfield or component had it before the dialog popped up.
   */
  public static String showInputDialogAndRestoreFocus(Component parentComponent, Object message, String title, int messageType) {
    // 1. Automatically find and remember the currently focused component
    final Component lastFocusedComponent = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    
    // 2. Show the dialog using the 7-parameter signature to enforce default text without changing the method signature.
    // Passing null to selectionValues and title to initialSelectionValue forces JOptionPane to display 'title' inside the textfield.
    Object input = JOptionPane.showInputDialog(
      parentComponent,
      message,
      title,
      messageType,
      null,
      null,
      title // This sets the DEFFADES value as the default text inside the textfield
    );
    
    // 3. Safely restore focus at the end of the Event Dispatch Thread queue
    if (lastFocusedComponent != null) {
      SwingUtilities.invokeLater(new Runnable() {
          @Override
          public void run() {
            if (lastFocusedComponent.isDisplayable() && lastFocusedComponent.isEnabled()) {
              lastFocusedComponent.requestFocus();
            }
          }
      });
    }
    
    return input == null ? null : input.toString();
  }
  
  /**
   * Shows an input dialog with a selection value and automatically restores focus
   * to whichever textfield or component had it before the dialog popped up.
   */
  public static Object showInputDialogAndRestoreFocus(
    Component parentComponent,
    Object message,
    String title,
    int messageType,
    javax.swing.Icon icon,
    Object[] selectionValues,
    Object initialSelectionValue
    ) {
    // 1. Automatically find and remember the currently focused component
    final Component lastFocusedComponent = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    
    // 2. Show the multi-parameter standard modal dialog
    Object input = JOptionPane.showInputDialog(
      parentComponent,
      message,
      title,
      messageType,
      icon,
      selectionValues,
      initialSelectionValue
    );
    
    // 3. Safely restore focus at the end of the Event Dispatch Thread queue
    if (lastFocusedComponent != null) {
      SwingUtilities.invokeLater(new Runnable() {
          @Override
          public void run() {
            if (lastFocusedComponent.isDisplayable() && lastFocusedComponent.isEnabled()) {
              lastFocusedComponent.requestFocus();
            }
          }
      });
    }
    
    return input;
  }
  
  /**
   * Shows a confirmation dialog and automatically restores focus to whichever
   * textfield or component had it before the dialog popped up.
   */
  public static int showConfirmDialogAndRestoreFocus(
    java.awt.Component parentComponent,
    Object message,
    String title,
    int optionType
    ) {
    // 1. Automatically find and remember the currently focused component
    final Component lastFocusedComponent = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    
    // 2. Show the standard confirmation dialog (returns int: OK, CANCEL etc.)
    int choice = JOptionPane.showConfirmDialog(parentComponent, message, title, optionType);
    
    // 3. Safely restore focus at the end of the Event Dispatch Thread queue
    if (lastFocusedComponent != null) {
      SwingUtilities.invokeLater(new Runnable() {
          @Override
          public void run() {
            if (lastFocusedComponent.isDisplayable() && lastFocusedComponent.isEnabled()) {
              lastFocusedComponent.requestFocus();
            }
          }
      });
    }
    
    return choice;
  }
  
  /**
   * Shows a confirmation dialog with a message type icon and automatically restores focus
   * to whichever textfield or component had it before the dialog popped up.
   */
  public static int showConfirmDialogAndRestoreFocus(
    java.awt.Component parentComponent,
    Object message,
    String title,
    int optionType,
    int messageType
    ) {
    // 1. Automatically find and remember the currently focused component
    final java.awt.Component lastFocusedComponent = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    
    // 2. Show the multi-parameter standard confirmation dialog
    int choice = javax.swing.JOptionPane.showConfirmDialog(parentComponent, message, title, optionType, messageType);
    
    // 3. Safely restore focus aggressively using requestFocus()
    if (lastFocusedComponent != null) {
      javax.swing.SwingUtilities.invokeLater(new Runnable() {
          @Override
          public void run() {
            if (lastFocusedComponent.isDisplayable() && lastFocusedComponent.isEnabled()) {
              lastFocusedComponent.requestFocus(); // Aggressive and guaranteed focus
            }
          }
      });
    }
    
    return choice;
  }
  
}
