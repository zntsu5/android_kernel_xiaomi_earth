/* SPDX-License-Identifier: GPL-2.0 */
/*
 * Provisional mtkpower ABI.
 *
 * The real command set comes from the vendor HAL. Anything here that does not
 * match it is harmless: unknown commands are recorded instead of failing
 * silently, see /proc/mtkpower.
 */
#ifndef _MTKPOWER_H
#define _MTKPOWER_H

#include <linux/types.h>
#include <linux/ioctl.h>

#define MTKPOWER_IOC_MAGIC 'p'

struct mtkpower_cmd {
	__u32 cmd;
	__s32 arg0;
	__s32 arg1;
	__s32 arg2;
	__s32 arg3;
};

#define MTKPOWER_GET_VERSION		_IOR(MTKPOWER_IOC_MAGIC, 0, __u32)
#define MTKPOWER_SET_POWER_MODE		_IOW(MTKPOWER_IOC_MAGIC, 1, struct mtkpower_cmd)
#define MTKPOWER_GET_POWER_MODE		_IOR(MTKPOWER_IOC_MAGIC, 2, __s32)
#define MTKPOWER_SET_USER_LIMIT		_IOW(MTKPOWER_IOC_MAGIC, 3, struct mtkpower_cmd)
#define MTKPOWER_GET_USER_LIMIT		_IOR(MTKPOWER_IOC_MAGIC, 4, struct mtkpower_cmd)
#define MTKPOWER_SET_LAUNCHER		_IOW(MTKPOWER_IOC_MAGIC, 5, __s32)
#define MTKPOWER_GET_LAUNCHER		_IOR(MTKPOWER_IOC_MAGIC, 6, __s32)
#define MTKPOWER_GET_FREQ_IDX		_IOWR(MTKPOWER_IOC_MAGIC, 7, struct mtkpower_cmd)

#define MTKPOWER_VERSION 0x00010000

#endif
