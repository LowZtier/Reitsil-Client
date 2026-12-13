#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <jni.h>

/* LWJGL 2 processes window messages on the thread that owns the display. */
static HWND window;
static WNDPROC previous;
static LONG dx,dy;
static BOOL broken,registered,wide;
static WNDPROC getProc(HWND hwnd) {
    return (WNDPROC)(wide ? GetWindowLongPtrW(hwnd,GWLP_WNDPROC) : GetWindowLongPtrA(hwnd,GWLP_WNDPROC));
}
static WNDPROC setProc(HWND hwnd,WNDPROC proc) {
    return (WNDPROC)(wide ? SetWindowLongPtrW(hwnd,GWLP_WNDPROC,(LONG_PTR)proc)
                          : SetWindowLongPtrA(hwnd,GWLP_WNDPROC,(LONG_PTR)proc));
}
static void unregisterMouse(void) {
    if (registered) {
        RAWINPUTDEVICE device={1,2,RIDEV_REMOVE,NULL};
        RegisterRawInputDevices(&device,1,sizeof(device));
        registered=FALSE;
    }
}
static LRESULT CALLBACK receive(HWND hwnd,UINT msg,WPARAM w,LPARAM l) {
    WNDPROC next=previous;
    if (msg==WM_INPUT && registered && GET_RAWINPUT_CODE_WPARAM(w)==RIM_INPUT) {
        RAWINPUT input;
        UINT size=sizeof(input);
        if (GetRawInputData((HRAWINPUT)l,RID_INPUT,&input,&size,sizeof(RAWINPUTHEADER))==(UINT)-1)
            broken=TRUE;
        else if (input.header.dwType==RIM_TYPEMOUSE) {
            RAWMOUSE *m=&input.data.mouse;
            if (m->usFlags & MOUSE_MOVE_ABSOLUTE) broken=TRUE;
            else { dx+=m->lLastX; dy-=m->lLastY; }
        }
    } else if (msg==WM_KILLFOCUS) dx=dy=0;
    else if (msg==WM_NCDESTROY) {
        unregisterMouse();
        window=NULL;
        broken=TRUE;
    }
    return wide ? CallWindowProcW(next,hwnd,msg,w,l) : CallWindowProcA(next,hwnd,msg,w,l);
}
JNIEXPORT jboolean JNICALL Java_dev_qiyu_input_RawMouse_attach(JNIEnv *env,jclass cls) {
    HWND hwnd=GetForegroundWindow();
    DWORD pid=0;
    if (!hwnd || window || GetWindowThreadProcessId(hwnd,&pid)!=GetCurrentThreadId()
        || pid!=GetCurrentProcessId()) return JNI_FALSE;
    RAWINPUTDEVICE current[32];
    UINT size=32;
    UINT count=GetRegisteredRawInputDevices(current,&size,sizeof(RAWINPUTDEVICE));
    if (count==(UINT)-1) return JNI_FALSE;
    for (UINT i=0;i<count;i++)
        if (current[i].usUsagePage==1 && (current[i].usUsage==2 || current[i].usUsage==0)) return JNI_FALSE;
    RAWINPUTDEVICE device={1,2,0,hwnd};
    if (!RegisterRawInputDevices(&device,1,sizeof(device))) return JNI_FALSE;
    registered=TRUE;
    wide=IsWindowUnicode(hwnd);
    previous=setProc(hwnd,receive);
    if (!previous) { unregisterMouse(); return JNI_FALSE; }
    window=hwnd; dx=dy=0; broken=FALSE;
    return JNI_TRUE;
}
JNIEXPORT void JNICALL Java_dev_qiyu_input_RawMouse_detach(JNIEnv *env,jclass cls) {
    unregisterMouse();
    if (window && getProc(window)==receive) {
        if (setProc(window,previous)) window=NULL;
    }
    dx=dy=0;
}
JNIEXPORT jboolean JNICALL Java_dev_qiyu_input_RawMouse_poll(JNIEnv *env,jclass cls,jintArray out) {
    if (!window || broken || GetForegroundWindow()!=window
        || getProc(window)!=receive) return JNI_FALSE;
    jint delta[2]={dx,dy};
    dx=dy=0;
    (*env)->SetIntArrayRegion(env,out,0,2,delta);
    return JNI_TRUE;
}

/* Resize the existing LWJGL window on its owner thread. WM_SIZE drives the
   normal Minecraft framebuffer, mouse clipping and GUI resize paths. */
static HWND borderless;
static LONG_PTR savedStyle,savedExStyle;
static WINDOWPLACEMENT savedPlace;
static const UINT frameFlags=SWP_FRAMECHANGED | SWP_NOACTIVATE | SWP_NOOWNERZORDER | SWP_NOZORDER;
static BOOL changeStyle(HWND hwnd,int index,LONG_PTR value) {
    SetLastError(ERROR_SUCCESS);
    return SetWindowLongPtrW(hwnd,index,value)!=0 || GetLastError()==ERROR_SUCCESS;
}
static BOOL restoreWindow(HWND hwnd) {
    BOOL ok=changeStyle(hwnd,GWL_STYLE,savedStyle);
    ok=changeStyle(hwnd,GWL_EXSTYLE,savedExStyle) && ok;
    ok=SetWindowPlacement(hwnd,&savedPlace) && ok;
    return SetWindowPos(hwnd,NULL,0,0,0,0,frameFlags|SWP_NOMOVE|SWP_NOSIZE) && ok;
}
JNIEXPORT jboolean JNICALL Java_dev_qiyu_input_RawMouse_setBorderless(JNIEnv *env,jclass cls,jboolean enter) {
    HWND hwnd=GetForegroundWindow();
    DWORD pid=0;
    if (!hwnd || GetWindowThreadProcessId(hwnd,&pid)!=GetCurrentThreadId()
        || pid!=GetCurrentProcessId() || GetAncestor(hwnd,GA_ROOT)!=hwnd) return JNI_FALSE;
    if (!enter) {
        if (hwnd!=borderless || !restoreWindow(hwnd)) return JNI_FALSE;
        borderless=NULL;
        return JNI_TRUE;
    }
    MONITORINFO monitor={.cbSize=sizeof(MONITORINFO)};
    savedPlace.length=sizeof(WINDOWPLACEMENT);
    if (borderless || IsIconic(hwnd) || !GetWindowPlacement(hwnd,&savedPlace)
        || !GetMonitorInfoW(MonitorFromWindow(hwnd,MONITOR_DEFAULTTONEAREST),&monitor)) return JNI_FALSE;
    RECT r=monitor.rcMonitor;
    savedStyle=GetWindowLongPtrW(hwnd,GWL_STYLE);
    savedExStyle=GetWindowLongPtrW(hwnd,GWL_EXSTYLE);
    if (savedStyle & WS_CHILD) return JNI_FALSE;
    LONG_PTR style=(savedStyle & ~(LONG_PTR)(WS_OVERLAPPEDWINDOW|WS_MAXIMIZE)) | WS_POPUP;
    LONG_PTR exStyle=savedExStyle & ~(LONG_PTR)(WS_EX_WINDOWEDGE|WS_EX_CLIENTEDGE|WS_EX_DLGMODALFRAME);
    if (!changeStyle(hwnd,GWL_STYLE,style) || !changeStyle(hwnd,GWL_EXSTYLE,exStyle)
        || !SetWindowPos(hwnd,NULL,r.left,r.top,r.right-r.left,r.bottom-r.top,frameFlags)) {
        restoreWindow(hwnd);
        return JNI_FALSE;
    }
    borderless=hwnd;
    return JNI_TRUE;
}
