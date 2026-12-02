// Copyright 2016 Proyectos y Sistemas de Mantenimiento SL (eProsima).
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.eprosima.idl.generator.manager;

import java.util.Iterator;
import java.util.Map;
import java.util.HashMap;
import java.util.Map.Entry;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

import org.stringtemplate.v4.*;
import org.stringtemplate.v4.misc.STMessage;

public class TemplateManager
{
    private Map<String, TemplateSTGroup> m_groups = new HashMap<String, TemplateSTGroup>();

    private boolean st_error_ = false;

    private TemplateSTGroup current_template_stgroup_ = null;

    private Object rendering_class_ = null;

    public TemplateSTGroup addGroup(String groupname)
    {
        TemplateSTGroup group = new TemplateSTGroup(groupname);
        m_groups.put(groupname, group);
        return group;
    }

    public TemplateSTGroup addGroupFromString(String groupname, String text)
    {
        TemplateSTGroup group = new TemplateSTGroup(groupname, text);
        m_groups.put(groupname, group);
        return group;
    }

    public TemplateGroup createTemplateGroup(String templatename)
    {
        TemplateGroup tg = new TemplateGroup(this);
        Set<Entry<String, TemplateSTGroup>> set = m_groups.entrySet();
        Iterator<Entry<String, TemplateSTGroup>> it = set.iterator();

        while(it.hasNext())
        {
            Map.Entry<String, TemplateSTGroup> m = it.next();

            // Groups that do not define the template do not take part in it.
            if (!m.getValue().get_stgroup().isDefined(templatename))
            {
                continue;
            }

            // Obtain instance
            TemplateST template = new TemplateST(m.getValue(), templatename);
            tg.addTemplate(m.getKey(), template);
        }

        return tg;
    }


    /*!
     * @brief Returns whether any loaded template group defines a template.
     */
    public boolean isTemplateDefined(String templatename)
    {
        for (TemplateSTGroup group : m_groups.values())
        {
            if (group.get_stgroup().isDefined(templatename))
            {
                return true;
            }
        }

        return false;
    }

    public STGroup createStringTemplateGroup(String templateGroupName)
    {
        return new STGroupFile(templateGroupName, '$', '$');
    }

    public void set_st_error()
    {
        st_error_ = true;
    }

    public boolean get_st_error()
    {
        return st_error_;
    }

    public void set_current_template_stgroup(TemplateSTGroup template_stgroup)
    {
        current_template_stgroup_ = template_stgroup;
    }

    public boolean is_enabled_custom_property_in_current_group(String custom_property)
    {
        if (null != current_template_stgroup_)
        {
            return current_template_stgroup_.is_enabled_custom_property(custom_property);
        }

        return false;
    }

    /*!
     * @brief Sets the class (struct, union, bitset, exception or interface) whose template is being rendered.
     */
    public void set_rendering_class(Object rendering_class)
    {
        rendering_class_ = rendering_class;
    }

    /*!
     * @brief Returns the class (struct, union, bitset, exception or interface) whose template is being rendered, or null.
     */
    public Object get_rendering_class()
    {
        return rendering_class_;
    }
}
