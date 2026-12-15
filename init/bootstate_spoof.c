// SPDX-License-Identifier: GPL-2.0
/*
 * Boot state reported through the kernel command line.
 *
 * The bootloader marks an unlocked device with verifiedbootstate=orange and
 * vbmeta.device_state=unlocked, init copies those into ro.boot.*, and anything
 * reading /proc/cmdline sees them too. Rewrite the saved command line before
 * init runs so both views agree. Only the boot state tokens are touched; the
 * verity mode, the slot and everything else stay as the bootloader set them.
 */

#include <linux/init.h>
#include <linux/kernel.h>
#include <linux/string.h>

static const struct {
	const char *from;
	const char *to;
} bootstate_tokens[] __initconst = {
	{ "androidboot.verifiedbootstate=orange", "androidboot.verifiedbootstate=green" },
	{ "androidboot.vbmeta.device_state=unlocked", "androidboot.vbmeta.device_state=locked" },
	{ "androidboot.flash.locked=0", "androidboot.flash.locked=1" },
};

/* every replacement is shorter or equal, so it can be done in place */
static void __init rewrite_token(char *cmdline, const char *from, const char *to)
{
	size_t from_len = strlen(from);
	size_t to_len = strlen(to);
	size_t tail;
	char *hit;

	if (to_len > from_len)
		return;

	while ((hit = strstr(cmdline, from))) {
		tail = strlen(hit + from_len) + 1;
		memcpy(hit, to, to_len);
		memmove(hit + to_len, hit + from_len, tail);
	}
}

static int __init bootstate_spoof_init(void)
{
	int i;

	for (i = 0; i < ARRAY_SIZE(bootstate_tokens); i++)
		rewrite_token(saved_command_line, bootstate_tokens[i].from,
			      bootstate_tokens[i].to);

	return 0;
}
late_initcall(bootstate_spoof_init);
