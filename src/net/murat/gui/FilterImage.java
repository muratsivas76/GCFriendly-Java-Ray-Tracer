// Murat Inan
package net.murat.gui;

import javax.swing.filechooser.*;

/**
 * Simple class for showing obj files
 *
 * @author Murat iNAN
 */
public 	class 	FilterImage
extends FileFilter
implements java.io.Serializable {
  
  /**
   * @param f All files
   * @return If is directory or is image file true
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
    
    if (name.endsWith(".jpg")  ||
      name.endsWith(".jpeg") ||
      name.endsWith(".png")) {
      return true;
    }
    
    return false;
  }
  
  /** @return "image" files*/
  public String getDescription () {
    return "IMAGE files";
  }
  
}
