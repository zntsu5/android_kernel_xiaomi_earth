/* SPDX-License-Identifier: GPL-2.0 */
/*
 * Provisional uniperf ABI.
 *
 * The real command set comes from the vendor HAL. Anything here that does not
 * match it is harmless: unknown commands are recorded instead of failing
 * silently, see /proc/uniperf.
 */
#ifndef _UNIPERF_H
#define _UNIPERF_H

#include <linux/types.h>
#include <linux/ioctl.h>

#define UNIPERF_IOC_MAGIC 'u'

struct uniperf_cmd {
	__u32 cmd;
	__s32 arg0;
	__s32 arg1;
	__s32 arg2;
	__s32 arg3;
};

/* one int back */
#define UNIPERF_GET_VERSION _IOR(UNIPERF_IOC_MAGIC, 0, __u32)
/* fill the struct with the current fpsgo view */
#define UNIPERF_GET_FPSGO _IOR(UNIPERF_IOC_MAGIC, 1, struct uniperf_cmd)
/* push a hint down */
#define UNIPERF_SET_HINT _IOW(UNIPERF_IOC_MAGIC, 2, struct uniperf_cmd)
/* read the last hint back */
#define UNIPERF_GET_HINT _IOWR(UNIPERF_IOC_MAGIC, 3, struct uniperf_cmd)

#define UNIPERF_VERSION 0x00010000

#endif
