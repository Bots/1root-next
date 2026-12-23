/*
 * Shared KernelSU endgame for both exploit paths.
 *
 * The 98260 and 99491 engines only differ in how they obtain CAP_SYS_MODULE
 * and the KASLR slide.  Everything after that is the same: locate the
 * installed KernelSU-family manager, verify the pinned module image, patch it
 * for this boot with ko_patch, load it with allow_shell=1, GRANT_ROOT, install
 * ksud, apply the feature policy, verify su, and restore enforcing.
 *
 * This module owns that shared half.  Callers supply only the paths and the
 * slide; the module fails closed on a hash mismatch or a failed patch.
 */
#ifndef KSU_ENDGAME_H
#define KSU_ENDGAME_H

#include <stddef.h>

struct ksu_feature {
    const char *name;
    const char *value;
};

/* Feature policy applied after GRANT_ROOT.  Data table so tests can assert
 * the su-request policy without parsing shell commands. */
extern const struct ksu_feature ksu_feature_policy[];
extern const size_t ksu_feature_policy_count;

struct ksu_endgame_config {
    const char *module;          /* pinned module image to verify and patch */
    const char *module_sha256;   /* expected SHA-256, NULL skips the check */
    const char *syms;            /* ko-syms table for this release */
    const char *release;         /* kernel release for vermagic */
    const char *patched;         /* output patched module path */
    const char *ksud;            /* staged ksud path */
    const char *manager_pkg;     /* optional selected manager package */
    const char *manager_lib;     /* optional selected libksud.so */
    int manager_appid;           /* optional selected appid (0 = auto) */
    unsigned long long slide;    /* KASLR slide */
    int disable_modules;         /* disable /data/adb/modules for this boot */
};

/* Locate an installed KernelSU-family manager.  Returns 0 on success. */
int ksu_endgame_find_manager(const char *want_pkg, const char *want_lib,
                             int want_appid, char *apk, size_t apkcap,
                             char *lib, size_t libcap, int *appid);

/* Verify the module hash, stage ksud, patch the module for this boot.
 * Returns 0 on success; fail-closed on mismatch or patch failure. */
int ksu_endgame_materialize(const struct ksu_endgame_config *cfg);

/* Load a patched module with allow_shell=1 (finit_module, init_module
 * fallback).  Returns 0 on success. */
int ksu_endgame_load_module(const char *path);

/* Load a module image from a memory buffer (init_module) or a file descriptor
 * (finit_module), with allow_shell=1.  Returns 0 on success; the last
 * attempted syscall's return and errno are stored in the out pointers. */
int ksu_endgame_load_fd(int fd, const void *buf, size_t len,
                        int *init_ret, int *init_errno,
                        int *finit_ret, int *finit_errno);

/* GRANT_ROOT via prctl or the KernelSU reboot magic.  Returns 0 when the
 * current process has euid 0 afterwards. */
int ksu_endgame_grant_root(void);

/* Install ksud and apply the feature policy (idempotent per boot). */
int ksu_endgame_stage_install(void);

/* Verify su, restore enforcing, finalize the feature config.  Prints
 * "ROOT DONE" on success. */
int ksu_endgame_finish(void);

/* Run a shell command as root (su when usable, else current root creds). */
int ksu_endgame_su_cmd(const char *cmd, char *out, size_t cap);

/* /proc/modules has a live kernelsu module. */
int ksu_endgame_module_live(void);

/* SHA-256 helpers and manifest lookup. */
int ksu_endgame_sha256_file(const char *path, char hex[65]);
int ksu_endgame_verify_hash(const char *path, const char *expected_hex);
int ksu_endgame_lookup_hash(const char *manifest, const char *rel,
                            char out[65]);

/* Dump the kernel ring buffer next to the payload and detect the RKP
 * +-128MB branch failure. */
void ksu_endgame_dump_kmsg(const char *tag);
int ksu_endgame_kmsg_bad(void);

/* State accessors for callers that need to log or reuse the resolved paths. */
const char *ksu_endgame_manager_pkg(void);
const char *ksu_endgame_ksud_path(void);
void ksu_endgame_set_manager(const char *pkg);
void ksu_endgame_set_ksud(const char *path);
void ksu_endgame_set_disable_modules(int on);

#endif
