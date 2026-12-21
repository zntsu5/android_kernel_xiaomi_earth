// SPDX-License-Identifier: GPL-2.0
/*
 * MediaTek mtkpower interface.
 *
 * The vendor.mediatek.hardware.power HAL talks to this device on newer MTK
 * vendor images. The command set is not published, so the driver keeps a ring
 * of the commands it does not recognise and prints them in /proc/mtkpower.
 * Run the vendor HAL once, read that file, and the ABI can be completed
 * without guessing.
 */
#define pr_fmt(fmt) "mtkpower: " fmt

#include <linux/module.h>
#include <linux/kernel.h>
#include <linux/fs.h>
#include <linux/miscdevice.h>
#include <linux/uaccess.h>
#include <linux/proc_fs.h>
#include <linux/seq_file.h>
#include <linux/mutex.h>

#include "mtkpower.h"

#define MTKPOWER_UNKNOWN_MAX 16

struct mtkpower_unknown {
	unsigned int cmd;
	unsigned int count;
};

static struct mtkpower_unknown unknown[MTKPOWER_UNKNOWN_MAX];
static unsigned int unknown_next;
static DEFINE_MUTEX(state_lock);

static s32 power_mode;
static s32 launcher_pid;
static struct mtkpower_cmd user_limit;
static unsigned long cmd_count;

static void note_unknown(unsigned int cmd)
{
	unsigned int i;

	for (i = 0; i < MTKPOWER_UNKNOWN_MAX; i++) {
		if (unknown[i].count && unknown[i].cmd == cmd) {
			unknown[i].count++;
			return;
		}
	}

	i = unknown_next;
	unknown_next = (unknown_next + 1) % MTKPOWER_UNKNOWN_MAX;
	unknown[i].cmd = cmd;
	unknown[i].count = 1;

	pr_info("unknown ioctl 0x%08x type 0x%02x nr %u size %u dir %u\n",
		cmd, _IOC_TYPE(cmd), _IOC_NR(cmd), _IOC_SIZE(cmd), _IOC_DIR(cmd));
}

static long mtkpower_ioctl(struct file *file, unsigned int cmd,
			   unsigned long arg)
{
	struct mtkpower_cmd c;
	u32 version = MTKPOWER_VERSION;
	s32 mode;

	switch (cmd) {
	case MTKPOWER_GET_VERSION:
		if (copy_to_user((void __user *)arg, &version, sizeof(version)))
			return -EFAULT;
		return 0;

	case MTKPOWER_SET_POWER_MODE:
		if (copy_from_user(&c, (void __user *)arg, sizeof(c)))
			return -EFAULT;
		mutex_lock(&state_lock);
		power_mode = c.arg0;
		cmd_count++;
		mutex_unlock(&state_lock);
		return 0;

	case MTKPOWER_GET_POWER_MODE:
		mutex_lock(&state_lock);
		mode = power_mode;
		mutex_unlock(&state_lock);
		if (copy_to_user((void __user *)arg, &mode, sizeof(mode)))
			return -EFAULT;
		return 0;

	case MTKPOWER_SET_USER_LIMIT:
		if (copy_from_user(&c, (void __user *)arg, sizeof(c)))
			return -EFAULT;
		mutex_lock(&state_lock);
		user_limit = c;
		cmd_count++;
		mutex_unlock(&state_lock);
		return 0;

	case MTKPOWER_GET_USER_LIMIT:
		mutex_lock(&state_lock);
		c = user_limit;
		mutex_unlock(&state_lock);
		if (copy_to_user((void __user *)arg, &c, sizeof(c)))
			return -EFAULT;
		return 0;

	case MTKPOWER_SET_LAUNCHER:
		if (copy_from_user(&mode, (void __user *)arg, sizeof(mode)))
			return -EFAULT;
		mutex_lock(&state_lock);
		launcher_pid = mode;
		cmd_count++;
		mutex_unlock(&state_lock);
		return 0;

	case MTKPOWER_GET_LAUNCHER:
		mutex_lock(&state_lock);
		mode = launcher_pid;
		mutex_unlock(&state_lock);
		if (copy_to_user((void __user *)arg, &mode, sizeof(mode)))
			return -EFAULT;
		return 0;

	case MTKPOWER_GET_FREQ_IDX:
		if (copy_from_user(&c, (void __user *)arg, sizeof(c)))
			return -EFAULT;
		c.arg0 = 0;
		c.arg1 = 0;
		if (copy_to_user((void __user *)arg, &c, sizeof(c)))
			return -EFAULT;
		return 0;
	}

	mutex_lock(&state_lock);
	note_unknown(cmd);
	mutex_unlock(&state_lock);
	return -ENOTTY;
}

static const struct file_operations mtkpower_fops = {
	.owner		= THIS_MODULE,
	.unlocked_ioctl	= mtkpower_ioctl,
#ifdef CONFIG_COMPAT
	.compat_ioctl	= mtkpower_ioctl,
#endif
};

static struct miscdevice mtkpower_dev = {
	.minor	= MISC_DYNAMIC_MINOR,
	.name	= "mtkpower",
	.fops	= &mtkpower_fops,
	.mode	= 0666,
};

static int mtkpower_show(struct seq_file *m, void *v)
{
	unsigned int i;

	mutex_lock(&state_lock);
	seq_printf(m, "version 0x%08x\n", MTKPOWER_VERSION);
	seq_printf(m, "commands %lu\n", cmd_count);
	seq_printf(m, "power mode %d\n", power_mode);
	seq_printf(m, "launcher pid %d\n", launcher_pid);
	seq_printf(m, "user limit %u %d %d %d %d\n", user_limit.cmd,
		   user_limit.arg0, user_limit.arg1, user_limit.arg2,
		   user_limit.arg3);

	seq_puts(m, "unknown:\n");
	for (i = 0; i < MTKPOWER_UNKNOWN_MAX; i++) {
		if (!unknown[i].count)
			continue;
		seq_printf(m, "  0x%08x count %u type 0x%02x nr %u size %u dir %u\n",
			   unknown[i].cmd, unknown[i].count,
			   _IOC_TYPE(unknown[i].cmd), _IOC_NR(unknown[i].cmd),
			   _IOC_SIZE(unknown[i].cmd), _IOC_DIR(unknown[i].cmd));
	}
	mutex_unlock(&state_lock);
	return 0;
}

static int mtkpower_proc_open(struct inode *inode, struct file *file)
{
	return single_open(file, mtkpower_show, NULL);
}

static const struct file_operations mtkpower_proc_fops = {
	.owner		= THIS_MODULE,
	.open		= mtkpower_proc_open,
	.read		= seq_read,
	.llseek		= seq_lseek,
	.release	= single_release,
};

static int __init mtkpower_init(void)
{
	int ret;

	ret = misc_register(&mtkpower_dev);
	if (ret) {
		pr_err("misc_register failed: %d\n", ret);
		return ret;
	}

	if (!proc_create("mtkpower", 0444, NULL, &mtkpower_proc_fops))
		pr_warn("proc_create failed, no /proc/mtkpower\n");

	pr_info("ready, /dev/mtkpower\n");
	return 0;
}

static void __exit mtkpower_exit(void)
{
	remove_proc_entry("mtkpower", NULL);
	misc_deregister(&mtkpower_dev);
}

module_init(mtkpower_init);
module_exit(mtkpower_exit);

MODULE_LICENSE("GPL v2");
MODULE_DESCRIPTION("MediaTek mtkpower interface");
