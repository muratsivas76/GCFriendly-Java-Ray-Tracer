// Murat Inan
package net.murat.gui;

import javax.swing.filechooser.*;

/**
 * Simple class for showing obj files
 *
 * @author Murat iNAN
 */
public 	class 	FilterObj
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
    
    if (name.endsWith(".obj")) {
      return true;
    }
    
    return false;
  }
  
  /** @return "obj" files*/
  public String getDescription () {
    return "OBJ files";
  }
  
}
