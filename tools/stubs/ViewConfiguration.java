package android.view;
public class ViewConfiguration {
 public static int getLongPressTimeout(){return 500;}
 public static ViewConfiguration get(android.content.Context c){return new ViewConfiguration();}
 public int getScaledTouchSlop(){return 10;}
}
