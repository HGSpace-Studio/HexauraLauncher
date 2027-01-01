
#include "environ/environ.h"
#include "utils.h"
#include "native_hooks.h"
#include "log.h"
#include "SDL3/SDL.h"

#include <bytehook.h>
#include <dlfcn.h>
#include <jni.h>
#include <stdlib.h>
#include <pthread.h>
#include <string.h>
#include <strings.h>

DECL_DLSYM(SDL_InitSubSystem)
DECL_DLSYM(SDL_OpenGamepad)
DECL_DLSYM(SDL_OpenJoystick)
DECL_DLSYM(SDL_CloseGamepad)
DECL_DLSYM(SDL_CloseJoystick)
DECL_DLSYM(SDL_SetHint);
DECL_DLSYM(SDL_SetTextInputArea);
DECL_DLSYM(SDL_SetError);
DECL_DLSYM(SDL_GetError);


static bool custom_SDL_InitSubSystem_Func(SDL_InitFlags flags) {
    // Call notifyLauncher on SDL_InitSubSystem, this sets up all the JNI stuff needed by SDL.
    TRY_ATTACH_ENV(dvm_env, pojav_environ->dalvikJavaVMPtr, "SDL_InitSubSystem failed!",
            SET_DLSYM_PTR(dlopen("libSDL3.so", RTLD_NOLOAD), SDL_SetError);
            if (SDL_SetError_p) SDL_SetError_p("Failed to load SDL launcher integration android-side. This is not an SDL bug, please contact the launcher developer.");
            return false;
            );

    // Just in case of bozo
    jint safeFlags;
    if (flags > INT32_MAX) {
        safeFlags = -1;
    } else safeFlags = (jint)flags;

    notifyLauncher(dvm_env, NOTIF_TYPE_SDL, (int[]){ACTION_INIT_LAUNCHER_INTEGRATION, safeFlags}, 2);

    // This is the normal for the launcher, the default in SDL is false.
    SET_DLSYM_PTR(dlopen("libSDL3.so", RTLD_NOLOAD), SDL_SetHint);
    if (SDL_SetHint_p) SDL_SetHint_p("SDL_RETURN_KEY_HIDES_IME", "true");
    // FIXME: MobileGlues has issues with passing in the proper EGL params to make this work
    const char *egl = getenv("POJAVEXEC_EGL");
    const char *eglBase = egl ? strrchr(egl, '/') : NULL;
    if (egl && strcmp(eglBase ? eglBase + 1 : egl, "libmobileglues.so") == 0) {
        SDL_SetHint_p("SDL_OPENGL_FORCE_SRGB_FRAMEBUFFER", "0");
    }
    // Minecraft disables SDL's on-screen keyboard by setting SDL_ENABLE_SCREEN_KEYBOARD=0
    // (desktop convention); on Android we still need the SDL text input / IME path.
    if (SDL_SetHint_p) SDL_SetHint_p("SDL_ENABLE_SCREEN_KEYBOARD", "1");
    // Keep the game in landscape: RenderPearl's hidden 320x480 utility window would otherwise make
    // SDL request a portrait Activity orientation and rotate the whole game by 90 degrees.
    if (SDL_SetHint_p) SDL_SetHint_p("SDL_ORIENTATIONS", "LandscapeLeft LandscapeRight");

    // Call original func after doing all the needed setup
    bool r = BYTEHOOK_CALL_PREV(custom_SDL_InitSubSystem_Func, SDL_InitSubSystem_t, flags);
    if (!r){
        SET_DLSYM_PTR(dlopen("libSDL3.so", RTLD_NOLOAD), SDL_GetError);
        LOGI("Amethyst-Android: SDL_InitSubsystem Error: %s", SDL_GetError_p());
    }
    BYTEHOOK_POP_STACK();
    return r;
}

//// This doesn't work because lwjgl doesn't use plt/got to access the bindings, fml
//static bool custom_SDL_SetTextInputArea_Func(SDL_Window *window, const SDL_Rect *rect, int cursor) {
//    TRY_ATTACH_ENV(SDL_GetTextInputArea);
//    notifyLauncher(dvm_env, NOTIF_TYPE_SDL, (int[]) {
//        ACTION_SEND_TEXTBOX_RECT,
//        rect->x, rect->y, rect->x + rect->w, rect->y + rect->h, cursor
//    }, 6);
//    int r = BYTEHOOK_CALL_PREV(custom_SDL_SetTextInputArea_Func, SDL_SetTextInputArea_t, window, rect, cursor);
//    BYTEHOOK_POP_STACK();
//    return r;
//}

/*
 * Tracked handle lists
 */
typedef struct joystick_node {
    SDL_Joystick *handle;
    struct joystick_node *next;
} joystick_node_t;

typedef struct gamepad_node {
    SDL_Gamepad *handle;
    struct gamepad_node *next;
} gamepad_node_t;

static pthread_mutex_t g_sdl_handles_mutex =
        PTHREAD_MUTEX_INITIALIZER;

static joystick_node_t *g_joysticks = NULL;
static gamepad_node_t *g_gamepads = NULL;

static int g_joystick_count = 0;
static int g_gamepad_count = 0;
static int g_active_sdl_device_count = 0;

/*
 * Called when the first SDL joystick/gamepad becomes active.
 */
static void on_sdl_input_active(void)
{
    LOGI("SDL controller integration active");
    TRY_ATTACH_ENV(dvm_env, pojav_environ->dalvikJavaVMPtr, "SDL_InitSubSystem failed!",
            SET_DLSYM_PTR(dlopen("libSDL3.so", RTLD_NOLOAD), SDL_SetError);
            if (SDL_SetError_p) SDL_SetError_p("Failed to load SDL launcher integration android-side. This is not an SDL bug, please contact the launcher developer.");
            return;
    );
    notifyLauncher(dvm_env, NOTIF_TYPE_SDL, (int[]){ACTION_INIT_CONTROLLER}, 1);

}

/*
 * Called when the last SDL joystick/gamepad becomes inactive.
 */
static void on_sdl_input_inactive(void)
{
    LOGI("SDL controller integration inactive");
    TRY_ATTACH_ENV(dvm_env, pojav_environ->dalvikJavaVMPtr, "SDL_InitSubSystem failed!",
            SET_DLSYM_PTR(dlopen("libSDL3.so", RTLD_NOLOAD), SDL_SetError);
            if (SDL_SetError_p) SDL_SetError_p("Failed to load SDL launcher integration android-side. This is not an SDL bug, please contact the launcher developer.");
            return;
    );
    notifyLauncher(dvm_env, NOTIF_TYPE_SDL, (int[]){ACTION_DEINIT_CONTROLLER}, 1);
}

/*
 * Joystick tracking
 */
static void track_joystick(SDL_Joystick *joystick)
{
    joystick_node_t *node;
    int became_active = 0;

    if (joystick == NULL)
        return;

    node = malloc(sizeof(*node));
    if (node == NULL) {
        LOGI("Failed to allocate joystick tracking node");
        return;
    }

    node->handle = joystick;

    pthread_mutex_lock(&g_sdl_handles_mutex);

    node->next = g_joysticks;
    g_joysticks = node;

    g_joystick_count++;

    if (g_active_sdl_device_count == 0)
        became_active = 1;

    g_active_sdl_device_count++;

    pthread_mutex_unlock(&g_sdl_handles_mutex);

    if (became_active)
        on_sdl_input_active();
}

static void untrack_joystick(SDL_Joystick *joystick)
{
    joystick_node_t **current;
    int became_inactive = 0;

    if (joystick == NULL)
        return;

    pthread_mutex_lock(&g_sdl_handles_mutex);

    current = &g_joysticks;

    while (*current != NULL) {
        if ((*current)->handle == joystick) {
            joystick_node_t *removed = *current;

            *current = removed->next;
            free(removed);

            if (g_joystick_count > 0)
                g_joystick_count--;

            if (g_active_sdl_device_count > 0)
                g_active_sdl_device_count--;

            if (g_active_sdl_device_count == 0)
                became_inactive = 1;

            break;
        }

        current = &(*current)->next;
    }

    pthread_mutex_unlock(&g_sdl_handles_mutex);

    if (became_inactive)
        on_sdl_input_inactive();
}

/*
 * Gamepad tracking
 */
static void track_gamepad(SDL_Gamepad *gamepad)
{
    gamepad_node_t *node;
    int became_active = 0;

    if (gamepad == NULL)
        return;

    node = malloc(sizeof(*node));
    if (node == NULL) {
        LOGI("Failed to allocate gamepad tracking node");
        return;
    }

    node->handle = gamepad;

    pthread_mutex_lock(&g_sdl_handles_mutex);

    node->next = g_gamepads;
    g_gamepads = node;

    g_gamepad_count++;

    if (g_active_sdl_device_count == 0)
        became_active = 1;

    g_active_sdl_device_count++;

    pthread_mutex_unlock(&g_sdl_handles_mutex);

    if (became_active)
        on_sdl_input_active();
}

static void untrack_gamepad(SDL_Gamepad *gamepad)
{
    gamepad_node_t **current;
    int became_inactive = 0;

    if (gamepad == NULL)
        return;

    pthread_mutex_lock(&g_sdl_handles_mutex);

    current = &g_gamepads;

    while (*current != NULL) {
        if ((*current)->handle == gamepad) {
            gamepad_node_t *removed = *current;

            *current = removed->next;
            free(removed);

            if (g_gamepad_count > 0)
                g_gamepad_count--;

            if (g_active_sdl_device_count > 0)
                g_active_sdl_device_count--;

            if (g_active_sdl_device_count == 0)
                became_inactive = 1;

            break;
        }

        current = &(*current)->next;
    }

    pthread_mutex_unlock(&g_sdl_handles_mutex);

    if (became_inactive)
        on_sdl_input_inactive();
}

/*
 * Hook functions
 */
static SDL_Joystick *
custom_SDL_OpenJoystick_Func(SDL_JoystickID instance_id)
{
    SDL_Joystick *result;

    LOGI("SDL_OpenJoystick(%d)", (int)instance_id);

    result = BYTEHOOK_CALL_PREV(
            custom_SDL_OpenJoystick_Func,
            SDL_OpenJoystick_t,
            instance_id
    );

    BYTEHOOK_POP_STACK();

    if (result != NULL) {
        track_joystick(result);

        LOGI(
                "Joystick opened: %p, active devices: %d",
                result,
                g_active_sdl_device_count
        );
    }

    return result;
}

static SDL_Gamepad *
custom_SDL_OpenGamepad_Func(SDL_JoystickID instance_id)
{
    SDL_Gamepad *result;

    LOGI("SDL_OpenGamepad(%d)", (int)instance_id);

    result = BYTEHOOK_CALL_PREV(
            custom_SDL_OpenGamepad_Func,
            SDL_OpenGamepad_t,
            instance_id
    );

    BYTEHOOK_POP_STACK();

    if (result != NULL) {
        track_gamepad(result);

        LOGI(
                "Gamepad opened: %p, active devices: %d",
                result,
                g_active_sdl_device_count
        );
    }

    return result;
}

static void
custom_SDL_CloseJoystick_Func(SDL_Joystick *joystick)
{
    LOGI("SDL_CloseJoystick(%p)", joystick);

    BYTEHOOK_CALL_PREV(
            custom_SDL_CloseJoystick_Func,
            SDL_CloseJoystick_t,
            joystick
    );

    BYTEHOOK_POP_STACK();

    untrack_joystick(joystick);

    LOGI(
            "Joystick closed: %p, active devices: %d",
            joystick,
            g_active_sdl_device_count
    );
}

static void
custom_SDL_CloseGamepad_Func(SDL_Gamepad *gamepad)
{
    LOGI("SDL_CloseGamepad(%p)", gamepad);

    BYTEHOOK_CALL_PREV(
            custom_SDL_CloseGamepad_Func,
            SDL_CloseGamepad_t,
            gamepad
    );

    BYTEHOOK_POP_STACK();

    untrack_gamepad(gamepad);

    LOGI(
            "Gamepad closed: %p, active devices: %d",
            gamepad,
            g_active_sdl_device_count
    );
}


/*
 * ---------------------------------------------------------------------------
 * Single-window Android: reuse the first SDL window for every later request.
 *
 * Since Minecraft 26.3 (RenderPearl) the game creates extra hidden SDL
 * windows while probing the graphics backend (one for the GL context, one
 * for capability tests) before creating its main window. SDL's Android video
 * driver only permits one window per process ("Android only supports one
 * window"), so those creation calls fail and the game aborts with
 * "Failed to create window for OpenGL after creating context".
 *
 * Redirect every SDL_CreateWindow / SDL_CreateWindowWithProperties call after
 * the first one to the primary window and reference count the destroy calls,
 * so the hidden probe windows become the real Android surface window.
 * ---------------------------------------------------------------------------
 */
static SDL_Window *g_primary_window = NULL;
static SDL_Window *g_last_event_window = NULL;
static size_t g_primary_window_extra_refs = 0;
static bool g_forced_es_profile = false;

DECL_DLSYM(SDL_GL_SetAttribute)
DECL_DLSYM(SDL_GL_GetAttribute)
DECL_DLSYM(SDL_CreateWindow)
DECL_DLSYM(SDL_CreateWindowWithProperties)
DECL_DLSYM(SDL_DestroyWindow)
DECL_DLSYM(SDL_SetWindowSize)
DECL_DLSYM(SDL_GetWindowFromEvent)
DECL_DLSYM(SDL_GetWindowFromID)
DECL_DLSYM(SDL_LoadObject)
DECL_DLSYM(SDL_UnloadObject)
DECL_DLSYM(SDL_LoadFunction)
DECL_DLSYM(SDL_EGL_GetProcAddress)

static bool sdlIsMobileGluesEgl(void) {
    const char *egl = getenv("POJAVEXEC_EGL");
    if (egl == NULL) return false;
    const char *base = strrchr(egl, '/');
    return strcasecmp(base != NULL ? base + 1 : egl, "libmobileglues.so") == 0;
}

static bool sdlGlesCompatEnabled(void) {
    if (sdlIsMobileGluesEgl()) return true;
    const char *renderer = getenv("AMETHYST_RENDERER");
    if (renderer == NULL) renderer = getenv("POJAV_RENDERER");
    if (renderer == NULL) return false;
    if (strstr(renderer, "zink") != NULL) return false;
    if (strstr(renderer, "desktopgl") != NULL) return false;
    if (strncmp(renderer, "opengles", 8) == 0) return true;
    return false;
}

static int sdlGlesMajorVersion(void) {
    const char *value = getenv("LIBGL_ES");
    int version = value != NULL ? (int) strtol(value, NULL, 0) : 3;
    if (version < 2 || version > 3) version = 3;
    return version;
}

/* Mobile ES renderers expect an ES profile context; SDL defaults to desktop GL. */
static void forceEglProfileEs(void) {
    if (g_forced_es_profile || !sdlGlesCompatEnabled()) return;
    SET_DLSYM_PTR(dlopen("libSDL3.so", RTLD_NOLOAD), SDL_GL_SetAttribute);
    SET_DLSYM_PTR(dlopen("libSDL3.so", RTLD_NOLOAD), SDL_GL_GetAttribute);
    if (SDL_GL_SetAttribute_p == NULL) return;

    int majorVersion = sdlGlesMajorVersion();
    SDL_GL_SetAttribute_p(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_ES);
    SDL_GL_SetAttribute_p(SDL_GL_CONTEXT_MAJOR_VERSION, majorVersion);
    if (majorVersion == 2) {
        SDL_GL_SetAttribute_p(SDL_GL_CONTEXT_MINOR_VERSION, 0);
    }
    if (SDL_GL_GetAttribute_p != NULL) {
        int flags = 0;
        if (SDL_GL_GetAttribute_p(SDL_GL_CONTEXT_FLAGS, &flags) &&
            (flags & SDL_GL_CONTEXT_FORWARD_COMPATIBLE_FLAG) != 0) {
            SDL_GL_SetAttribute_p(SDL_GL_CONTEXT_FLAGS,
                                  flags & ~SDL_GL_CONTEXT_FORWARD_COMPATIBLE_FLAG);
        }
    }
    g_forced_es_profile = true;
}

static SDL_Window *reusePrimaryWindow(void) {
    if (g_primary_window == NULL) return NULL;
    ++g_primary_window_extra_refs;
    LOGI("SDL_Hook: reusing primary window %p (extra refs=%zu)", g_primary_window, g_primary_window_extra_refs);
    return g_primary_window;
}

static bool releasePrimaryWindow(SDL_Window *window) {
    if (window == g_primary_window) {
        if (g_primary_window_extra_refs > 0) {
            --g_primary_window_extra_refs;
            return false;
        }
        g_primary_window = NULL;
    }
    return true;
}

static SDL_Window *custom_SDL_CreateWindow_Func(const char *title, int w, int h, SDL_WindowFlags flags) {
    forceEglProfileEs();
    if (g_primary_window != NULL) {
        BYTEHOOK_POP_STACK();
        return reusePrimaryWindow();
    }
    SDL_Window *wnd = BYTEHOOK_CALL_PREV(custom_SDL_CreateWindow_Func, SDL_CreateWindow_t, title, w, h, flags);
    BYTEHOOK_POP_STACK();
    if (wnd != NULL) g_primary_window = wnd;
    return wnd;
}

static SDL_Window *custom_SDL_CreateWindowWithProperties_Func(SDL_PropertiesID props) {
    forceEglProfileEs();
    if (g_primary_window != NULL) {
        BYTEHOOK_POP_STACK();
        return reusePrimaryWindow();
    }
    SDL_Window *wnd = BYTEHOOK_CALL_PREV(custom_SDL_CreateWindowWithProperties_Func,
                                         SDL_CreateWindowWithProperties_t, props);
    BYTEHOOK_POP_STACK();
    if (wnd != NULL) g_primary_window = wnd;
    return wnd;
}

static void custom_SDL_DestroyWindow_Func(SDL_Window *window) {
    if (releasePrimaryWindow(window)) {
        BYTEHOOK_CALL_PREV(custom_SDL_DestroyWindow_Func, SDL_DestroyWindow_t, window);
    }
    BYTEHOOK_POP_STACK();
}

static bool custom_SDL_SetWindowSize_Func(SDL_Window *window, int w, int h) {
    (void) window; (void) w; (void) h;
    BYTEHOOK_POP_STACK();
    return true;
}

static SDL_Window *custom_SDL_GetWindowFromEvent_Func(const SDL_Event *event) {
    SDL_Window *window = BYTEHOOK_CALL_PREV(custom_SDL_GetWindowFromEvent_Func, SDL_GetWindowFromEvent_t, event);
    if (window != NULL) g_last_event_window = window;
    else if (g_last_event_window != NULL) window = g_last_event_window;
    BYTEHOOK_POP_STACK();
    return window;
}

static SDL_Window *custom_SDL_GetWindowFromID_Func(SDL_WindowID id) {
    SDL_Window *window = BYTEHOOK_CALL_PREV(custom_SDL_GetWindowFromID_Func, SDL_GetWindowFromID_t, id);
    if (window != NULL) g_last_event_window = window;
    else if (g_last_event_window != NULL) window = g_last_event_window;
    BYTEHOOK_POP_STACK();
    return window;
}


/* ---------- EGL normalization for mobile ES renderers (MobileGlues etc.) ---------- */
typedef void *EGLDisplay;
typedef void *EGLConfig;
typedef int EGLint;
typedef int EGLBoolean;

typedef EGLBoolean (*eglChooseConfig_t)(EGLDisplay dpy, const EGLint *attrib_list, EGLConfig *configs, EGLint config_size, EGLint *num_config);
typedef void *(*eglCreateContext_t)(EGLDisplay dpy, EGLConfig config, void *share, const EGLint *attrib_list);
typedef EGLBoolean (*eglSwapBuffers_t)(EGLDisplay dpy, void *surface);

#define EGL_NONE              0x3038
#define EGL_RENDERABLE_TYPE   0x3040
#define EGL_OPENGL_BIT        0x0008
#define EGL_OPENGL_ES2_BIT    0x0004
#define EGL_OPENGL_ES3_BIT    0x0040
#define EGL_CONTEXT_CLIENT_VERSION    0x3098
#define EGL_CONTEXT_MAJOR_VERSION_KHR 0x3098
#define EGL_CONTEXT_MINOR_VERSION_KHR 0x30FB

static eglChooseConfig_t sOrigEglChooseConfig = NULL;
static eglCreateContext_t sOrigEglCreateContext = NULL;
static eglSwapBuffers_t sOrigEglSwapBuffers = NULL;

static EGLBoolean normalizeEglChooseConfigList(const EGLint *attrib_list, EGLint *fixed, int cap) {
    if (attrib_list == NULL) return 0;
    int n = 0;
    for (int i = 0; n < cap - 2; i += 2) {
        EGLint attr = attrib_list[i];
        EGLint val = attrib_list[i + 1];
        if (attr == EGL_NONE) {
            fixed[n] = EGL_NONE;
            fixed[n + 1] = 0;
            n += 2;
            break;
        }
        if (attr == EGL_RENDERABLE_TYPE) {
            if ((val & (EGL_OPENGL_ES3_BIT | EGL_OPENGL_BIT)) != 0 && (val & EGL_OPENGL_ES2_BIT) == 0) {
                val = (val & ~(EGL_OPENGL_ES3_BIT | EGL_OPENGL_BIT)) | EGL_OPENGL_ES2_BIT;
            }
        }
        fixed[n] = attr;
        fixed[n + 1] = val;
        n += 2;
    }
    return n > 0;
}

static int normalizeEglContextAttribs(const EGLint *attrib_list, EGLint *fixed, int cap, bool esSemantics) {
    int version = 0;
    if (attrib_list == NULL) return 0;
    int n = 0;
    for (int i = 0; n < cap - 2; i += 2) {
        EGLint attr = attrib_list[i];
        EGLint val = attrib_list[i + 1];
        if (attr == EGL_NONE) break;
        if (attr == EGL_CONTEXT_MAJOR_VERSION_KHR) {
            if (version == 0) version = val;
            continue;
        }
        if (attr == EGL_CONTEXT_MINOR_VERSION_KHR) continue;
        fixed[n] = attr;
        fixed[n + 1] = val;
        n += 2;
    }
    if (esSemantics && version > 0) {
        if (n >= cap - 2) return 0;
        fixed[n++] = EGL_CONTEXT_CLIENT_VERSION;
        fixed[n++] = version;
    }
    if (n >= cap - 2) return 0;
    fixed[n++] = EGL_NONE;
    fixed[n++] = 0;
    return version;
}

static void *proxyEglCreateContext(EGLDisplay dpy, EGLConfig config, void *share, const EGLint *attrib_list) {
    if (sOrigEglCreateContext == NULL) return NULL;
    void *ctx = sOrigEglCreateContext(dpy, config, share, attrib_list);
    if (ctx != NULL || !sdlGlesCompatEnabled()) return ctx;
    bool esSemantics = g_forced_es_profile;
    EGLint fixed[64];
    int version = normalizeEglContextAttribs(attrib_list, fixed, 64, esSemantics);
    if (version == 0) return ctx;
    LOGI("SDL_Hook: retrying eglCreateContext without KHR version attrs (CV=%d)", version);
    ctx = sOrigEglCreateContext(dpy, config, share, fixed);
    if (ctx != NULL || !esSemantics || version <= 2) return ctx;
    int fallbackVersion = sdlGlesMajorVersion();
    LOGI("SDL_Hook: retrying eglCreateContext with renderer ES version CV=%d after CV=%d failed", fallbackVersion, version);
    EGLint fallback[3] = {EGL_CONTEXT_CLIENT_VERSION, fallbackVersion, EGL_NONE};
    return sOrigEglCreateContext(dpy, config, share, fallback);
}

static EGLBoolean proxyEglChooseConfig(EGLDisplay dpy, const EGLint *attrib_list, EGLConfig *configs, EGLint config_size, EGLint *num_config) {
    if (sOrigEglChooseConfig == NULL) return 0;
    EGLBoolean result = sOrigEglChooseConfig(dpy, attrib_list, configs, config_size, num_config);
    if (result && (num_config == NULL || *num_config > 0)) return result;
    if (!sdlGlesCompatEnabled()) return result;
    EGLint fixed[64];
    if (!normalizeEglChooseConfigList(attrib_list, fixed, 64)) return result;
    EGLint fallbackCount = 0;
    EGLBoolean fallbackResult = sOrigEglChooseConfig(dpy, fixed, configs, config_size, &fallbackCount);
    if (fallbackResult && num_config != NULL) *num_config = fallbackCount;
    LOGI("SDL_Hook: eglChooseConfig compatibility fallback result=%d count=%d", fallbackResult, fallbackCount);
    return fallbackResult;
}

static EGLBoolean proxyEglSwapBuffers(EGLDisplay dpy, void *surface) {
    if (sOrigEglSwapBuffers == NULL) return 0;
    return sOrigEglSwapBuffers(dpy, surface);
}

static void *injectEglProxy(const char *name, void *resolved) {
    if (name == NULL) return resolved;
    if (strcmp(name, "eglChooseConfig") == 0) {
        if (resolved != NULL && sOrigEglChooseConfig == NULL) sOrigEglChooseConfig = (eglChooseConfig_t) resolved;
        if (sOrigEglChooseConfig != NULL && resolved != (void *) proxyEglChooseConfig) resolved = (void *) proxyEglChooseConfig;
    } else if (strcmp(name, "eglCreateContext") == 0) {
        if (resolved != NULL && sOrigEglCreateContext == NULL) sOrigEglCreateContext = (eglCreateContext_t) resolved;
        if (sOrigEglCreateContext != NULL && resolved != (void *) proxyEglCreateContext) resolved = (void *) proxyEglCreateContext;
    } else if (strcmp(name, "eglSwapBuffers") == 0) {
        if (resolved != NULL && sOrigEglSwapBuffers == NULL) sOrigEglSwapBuffers = (eglSwapBuffers_t) resolved;
        if (sOrigEglSwapBuffers != NULL && resolved != (void *) proxyEglSwapBuffers) resolved = (void *) proxyEglSwapBuffers;
    }
    return resolved;
}

static SDL_FunctionPointer custom_SDL_LoadFunction_Func(SDL_SharedObject *handle, const char *name) {
    SDL_FunctionPointer r = BYTEHOOK_CALL_PREV(custom_SDL_LoadFunction_Func, SDL_LoadFunction_t, handle, name);
    BYTEHOOK_POP_STACK();
    return (SDL_FunctionPointer) injectEglProxy(name, (void *) (uintptr_t) r);
}

static SDL_FunctionPointer custom_SDL_EGLGetProcAddress_Func(const char *proc) {
    SDL_FunctionPointer r = BYTEHOOK_CALL_PREV(custom_SDL_EGLGetProcAddress_Func, SDL_EGL_GetProcAddress_t, proc);
    BYTEHOOK_POP_STACK();
    return (SDL_FunctionPointer) injectEglProxy(proc, (void *) (uintptr_t) r);
}

/* ---------- dlsym-level proxies for LWJGL's libffi bindings ---------- */
/* LWJGL resolves SDL symbols with dlsym and calls the returned pointers directly,
 * so bytehook GOT patching alone cannot intercept them; custom_dlsym routes
 * those lookups through the same proxy logic here. */
typedef SDL_Window *(*sdlCreateWindowFn)(const char *, int, int, SDL_WindowFlags);
typedef SDL_Window *(*sdlCreateWindowWithPropsFn)(SDL_PropertiesID);
typedef void (*sdlDestroyWindowFn)(SDL_Window *);
typedef bool (*sdlSetWindowSizeFn)(SDL_Window *, int, int);
typedef SDL_Window *(*sdlGetWindowFromEventFn)(const SDL_Event *);
typedef SDL_Window *(*sdlGetWindowFromIDFn)(SDL_WindowID);
typedef void *(*sdlLoadFunctionFn)(void *, const char *);
typedef void *(*sdlEglGetProcAddressFn)(const char *);
typedef bool (*sdlGetWindowSizeInPixelsFn)(SDL_Window *, int *, int *);
static sdlGetWindowSizeInPixelsFn p_SDL_GetWindowSizeInPixels = NULL;
static bool proxy_SDL_GetWindowSizeInPixels(SDL_Window *window, int *w, int *h) {
    bool r = p_SDL_GetWindowSizeInPixels(window, w, h);
    LOGI("SDL_Hook: GetWindowSizeInPixels -> %dx%d", w ? *w : -1, h ? *h : -1);
    return r;
}

static sdlLoadFunctionFn p_SDL_LoadFunction = NULL;
static sdlEglGetProcAddressFn p_SDL_EGLGetProcAddress = NULL;
static sdlCreateWindowFn p_SDL_CreateWindow = NULL;
static sdlCreateWindowWithPropsFn p_SDL_CreateWindowWithProperties = NULL;
static sdlDestroyWindowFn p_SDL_DestroyWindow = NULL;
static sdlSetWindowSizeFn p_SDL_SetWindowSize = NULL;
static sdlGetWindowFromEventFn p_SDL_GetWindowFromEvent = NULL;
static sdlGetWindowFromIDFn p_SDL_GetWindowFromID = NULL;

static SDL_Window *proxy_SDL_CreateWindow(const char *title, int w, int h, SDL_WindowFlags flags) {
    forceEglProfileEs();
    if (g_primary_window != NULL) return reusePrimaryWindow();
    SDL_Window *wnd = p_SDL_CreateWindow(title, w, h, flags);
    if (wnd != NULL) g_primary_window = wnd;
    return wnd;
}

static SDL_Window *proxy_SDL_CreateWindowWithProperties(SDL_PropertiesID props) {
    forceEglProfileEs();
    if (g_primary_window != NULL) return reusePrimaryWindow();
    SDL_Window *wnd = p_SDL_CreateWindowWithProperties(props);
    if (wnd != NULL) g_primary_window = wnd;
    return wnd;
}

static void proxy_SDL_DestroyWindow(SDL_Window *window) {
    if (releasePrimaryWindow(window)) p_SDL_DestroyWindow(window);
}

static bool proxy_SDL_SetWindowSize(SDL_Window *window, int w, int h) {
    (void) window; (void) w; (void) h;
    return true;
}

static SDL_Window *proxy_SDL_GetWindowFromEvent(const SDL_Event *event) {
    SDL_Window *window = p_SDL_GetWindowFromEvent(event);
    if (window != NULL) g_last_event_window = window;
    else if (g_last_event_window != NULL) window = g_last_event_window;
    return window;
}

static SDL_Window *proxy_SDL_GetWindowFromID(SDL_WindowID id) {
    SDL_Window *window = p_SDL_GetWindowFromID(id);
    if (window != NULL) g_last_event_window = window;
    else if (g_last_event_window != NULL) window = g_last_event_window;
    return window;
}

static void *proxy_SDL_LoadFunction(void *handle, const char *name) {
    return injectEglProxy(name, p_SDL_LoadFunction(handle, name));
}

static void *proxy_SDL_EGLGetProcAddress(const char *proc) {
    return injectEglProxy(proc, p_SDL_EGLGetProcAddress(proc));
}

void *sdlDlsymProxy(const char *symbol, void *real) {
    if (symbol == NULL || real == NULL) return NULL;
    if (strcmp(symbol, "SDL_CreateWindow") == 0) {
        if (p_SDL_CreateWindow == NULL) p_SDL_CreateWindow = (sdlCreateWindowFn) real;
        return (void *) proxy_SDL_CreateWindow;
    }
    if (strcmp(symbol, "SDL_CreateWindowWithProperties") == 0) {
        if (p_SDL_CreateWindowWithProperties == NULL) p_SDL_CreateWindowWithProperties = (sdlCreateWindowWithPropsFn) real;
        return (void *) proxy_SDL_CreateWindowWithProperties;
    }
    if (strcmp(symbol, "SDL_DestroyWindow") == 0) {
        if (p_SDL_DestroyWindow == NULL) p_SDL_DestroyWindow = (sdlDestroyWindowFn) real;
        return (void *) proxy_SDL_DestroyWindow;
    }
    if (strcmp(symbol, "SDL_SetWindowSize") == 0) {
        if (p_SDL_SetWindowSize == NULL) p_SDL_SetWindowSize = (sdlSetWindowSizeFn) real;
        return (void *) proxy_SDL_SetWindowSize;
    }
    if (strcmp(symbol, "SDL_GetWindowFromEvent") == 0) {
        if (p_SDL_GetWindowFromEvent == NULL) p_SDL_GetWindowFromEvent = (sdlGetWindowFromEventFn) real;
        return (void *) proxy_SDL_GetWindowFromEvent;
    }
    if (strcmp(symbol, "SDL_GetWindowFromID") == 0) {
        if (p_SDL_GetWindowFromID == NULL) p_SDL_GetWindowFromID = (sdlGetWindowFromIDFn) real;
        return (void *) proxy_SDL_GetWindowFromID;
    }
    if (strcmp(symbol, "SDL_GetWindowSizeInPixels") == 0) {
        if (p_SDL_GetWindowSizeInPixels == NULL) p_SDL_GetWindowSizeInPixels = (sdlGetWindowSizeInPixelsFn) real;
        return (void *) proxy_SDL_GetWindowSizeInPixels;
    }
    if (strcmp(symbol, "SDL_LoadFunction") == 0) {
        if (p_SDL_LoadFunction == NULL) p_SDL_LoadFunction = (sdlLoadFunctionFn) real;
        return (void *) proxy_SDL_LoadFunction;
    }
    if (strcmp(symbol, "SDL_EGL_GetProcAddress") == 0) {
        if (p_SDL_EGLGetProcAddress == NULL) p_SDL_EGLGetProcAddress = (sdlEglGetProcAddressFn) real;
        return (void *) proxy_SDL_EGLGetProcAddress;
    }
    return NULL;
}

void create_sdl_hooks(bytehook_hook_all_t bytehook_hook_all_p) {
    // Don't set callee_path_name to anything besides NULL or else it won't be able to find the symbol
    bytehook_stub_t stub_SDL_InitSubSystem = bytehook_hook_all_p(NULL, "SDL_InitSubSystem", &custom_SDL_InitSubSystem_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_OpenJoystick = bytehook_hook_all_p(NULL, "SDL_OpenJoystick", &custom_SDL_OpenJoystick_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_OpenGamepad  = bytehook_hook_all_p(NULL, "SDL_OpenGamepad",  &custom_SDL_OpenGamepad_Func,  NULL, NULL);
    bytehook_stub_t stub_SDL_CloseJoystick = bytehook_hook_all_p(NULL, "SDL_CloseJoystick", &custom_SDL_CloseJoystick_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_CloseGamepad  = bytehook_hook_all_p(NULL, "SDL_CloseGamepad",  &custom_SDL_CloseGamepad_Func,  NULL, NULL);
    // RenderPearl (MC 26.3+) single-window reuse
    bytehook_stub_t stub_SDL_CreateWindow = bytehook_hook_all_p(NULL, "SDL_CreateWindow", &custom_SDL_CreateWindow_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_CreateWindowWithProperties = bytehook_hook_all_p(NULL, "SDL_CreateWindowWithProperties", &custom_SDL_CreateWindowWithProperties_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_DestroyWindow = bytehook_hook_all_p(NULL, "SDL_DestroyWindow", &custom_SDL_DestroyWindow_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_SetWindowSize = bytehook_hook_all_p(NULL, "SDL_SetWindowSize", &custom_SDL_SetWindowSize_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_GetWindowFromEvent = bytehook_hook_all_p(NULL, "SDL_GetWindowFromEvent", &custom_SDL_GetWindowFromEvent_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_GetWindowFromID = bytehook_hook_all_p(NULL, "SDL_GetWindowFromID", &custom_SDL_GetWindowFromID_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_LoadFunction = bytehook_hook_all_p(NULL, "SDL_LoadFunction", &custom_SDL_LoadFunction_Func, NULL, NULL);
    bytehook_stub_t stub_SDL_EGLGetProcAddress = bytehook_hook_all_p(NULL, "SDL_EGL_GetProcAddress", &custom_SDL_EGLGetProcAddress_Func, NULL, NULL);
    LOGI("Successfully initialized SDL hooks, stub: %p win=%p winProps=%p destroy=%p resize=%p ev=%p id=%p loadFn=%p eglProc=%p\n",
         stub_SDL_InitSubSystem, stub_SDL_CreateWindow, stub_SDL_CreateWindowWithProperties,
         stub_SDL_DestroyWindow, stub_SDL_SetWindowSize, stub_SDL_GetWindowFromEvent, stub_SDL_GetWindowFromID,
         stub_SDL_LoadFunction, stub_SDL_EGLGetProcAddress);
    (void) stub_SDL_LoadFunction; (void) stub_SDL_EGLGetProcAddress;
}