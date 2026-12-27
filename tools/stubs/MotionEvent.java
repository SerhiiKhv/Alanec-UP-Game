package android.view;
public class MotionEvent {
public static final int ACTION_UP=1,ACTION_DOWN=0; float x,y;
public MotionEvent(float x,float y){this.x=x;this.y=y;}
public int action;public int getActionMasked(){return action;}public static final int ACTION_MOVE=2,ACTION_CANCEL=3,ACTION_POINTER_DOWN=5; public int getAction(){return 1;} public float getX(){return x;}public float getY(){return y;}
}
