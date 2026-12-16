/*
 * BSD 2-Clause License
 *
 * Copyright (c) 2026, Corndwell
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package com.osrsitems.sellsmart;

import java.util.Collections;
import java.util.List;

final class SetRecipe
{
	final int id;
	final int noteId;
	final String name;
	final int label;
	final boolean members;
	final List<Component> components;

	SetRecipe(int id, int noteId, String name, int label, boolean members, List<Component> components)
	{
		this.id = id;
		this.noteId = noteId;
		this.name = name;
		this.label = label;
		this.members = members;
		this.components = Collections.unmodifiableList(components);
	}

	static final class Component
	{
		final int id;
		final int noteId;
		final String name;
		final int quantity;
		final boolean stackable;

		Component(int id, int noteId, String name, int quantity, boolean stackable)
		{
			this.id = id;
			this.noteId = noteId;
			this.name = name;
			this.quantity = quantity;
			this.stackable = stackable;
		}

		int notedOrSelf()
		{
			return noteId > 0 ? noteId : id;
		}
	}
}
