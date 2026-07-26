// Murat Inan
package net.murat.gui;

import javax.swing.filechooser.*;

/**
 * Simple class for showing obj files
 *
 * @author Murat iNAN
 */
public 	class 	FilterObjText
extends FileFilter
implements java.io.Serializable {
  
  /**
   * @param f All files
   * @return If is directory or is obj file true
   *         otherwise false
   */
  public boolean accept(java.io.File f) {
    if (f.isDirectory()) {
      return true;
    }
    
    String name = f.getName();
    
    if (name != null) {
      name = name.toLowerCase();
    } else return false;
    
    if (name.endsWith(".obj") ||
      name.endsWith(".java") ||
      name.endsWith(".txt")) {
      return true;
    }
    
    return false;
  }
  
  /** @return "obj/txt" files*/
  public String getDescription () {
    return "OBJ/TXT files";
  }
  
}
