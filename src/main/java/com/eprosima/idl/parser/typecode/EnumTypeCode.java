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

package com.eprosima.idl.parser.typecode;

import java.util.HashSet;
import java.util.Set;

import com.eprosima.idl.context.Context;
import com.eprosima.idl.parser.exception.ParseException;
import com.eprosima.idl.parser.exception.RuntimeGenerationException;
import com.eprosima.idl.parser.tree.Annotation;

import org.stringtemplate.v4.ST;


public class EnumTypeCode extends MemberedTypeCode
{
    public EnumTypeCode(
            String scope,
            String name)
    {
        super(Kind.KIND_ENUM, scope, name);
    }

    @Override
    public boolean isPrimitive()
    {
        return true;
    }

    @Override
    public boolean isIsType_c()
    {
        return true;
    }

    @Override
    public boolean isIsEnumType()
    {
        return true;
    }

    @Override
    public String getTypeIdentifier()
    {
        return "EK_MINIMAL";
    }

    @Override
    public boolean isObjectType()
    {
        return true;
    }

    public void addMember(
            EnumMember member)
    {
        addMember(null, member);
    }

    public void addMember(
            Context ctx,
            EnumMember member)
    {
        if (member.isAnnotationValue())
        {
            String annotation_value = member.getAnnotationValueValue();
            annotation_value = null == annotation_value ? "" : annotation_value.trim();
            String error_prefix = "Error in member " + member.getName() + ": @" + Annotation.value_str;

            if (annotation_value.isEmpty())
            {
                throw new ParseException(null, error_prefix + " requires a value.");
            }

            try
            {
                // Decoded as a long, so a value out of the range of the enumeration is reported as such below.
                next_value_ = Long.decode(null == ctx ? annotation_value : ctx.evaluate_literal(annotation_value));
            }
            catch (NumberFormatException | ParseException ex)
            {
                throw new ParseException(null, "Error in member " + member.getName() + ": cannot evaluate '@" +
                        Annotation.value_str + "(" + annotation_value + ")'.");
            }
        }

        check_value_fits_bit_bound(member.getName(), next_value_);

        if (!used_values_.add(next_value_))
        {
            throw new ParseException(null, "Error in member " + member.getName() +
                    ": value " + next_value_ + " is already used by another literal.");
        }

        // The value fits in an int once checked. The next implicit value is kept in a long so the one following
        // the maximum value is rejected instead of wrapping around.
        member.setValue((int)next_value_);
        next_value_ = (long)member.getValue() + 1;

        if (!addMember((Member)member))
        {
            throw new ParseException(null, "Error in member " + member.getName() + ": it was defined previously.");
        }
    }

    @Override
    public String getCppTypename()
    {
        ST st = getCppTypenameFromStringTemplate();
        st.add("name", getScopedname());
        return st.render();
    }

    @Override
    public String getCTypename()
    {
        ST st = getCTypenameFromStringTemplate();
        st.add("name", getCScopedname());
        return st.render();
    }

    @Override
    public String getJavaTypename()
    {
        ST st = getJavaTypenameFromStringTemplate();
        st.add("name", getJavaScopedname());
        return st.render();
    }

    @Override
    public String getIdlTypename()
    {
        ST st = getIdlTypenameFromStringTemplate();
        st.add("name", getScopedname());
        return st.render();
    }

    @Override
    public String getInitialValue()
    {
        String initial_value = getMembers().size() > 0 ? getScopedname() + "::" + getMembers().get(0).getName() : "";
        for (Member m : getMembers())
        {
            if (m.isAnnotationDefaultLiteral())
            {
                initial_value = getScopedname() + "::" + m.getName();
                break;
            }
        }

        return initial_value;
    }

    @Override
    public String getJavaInitialValue()
    {
        if (getMembers().size() > 0)
        {
            return javapackage + getJavaScopedname() + "." + getMembers().get(0).getName();
        }

        return "";
    }

    @Override
    public String getSize()
    {
        if (bit_bound_ <= 8)
        {
            return "1";
        }
        else if (bit_bound_ <= 16)
        {
            return "2";
        }

        return "4";
    }

    @Override
    public boolean isIsBounded()
    {
        return true;
    }

    @Override
    public boolean isIsPlain()
    {
        return true;
    }

    public int getBitBound()
    {
        return bit_bound_;
    }

    /*!
     * @brief Returns the signed integer type that holds the values of this enumeration, which depends on its
     * @bit_bound as defined by XTypes 1.3 (Table 32): int8_t for 1-8 bits, int16_t for 9-16 bits and int32_t for
     * 17-32 bits.
     */
    public String getBoundType()
    {
        if (bit_bound_ <= 8)
        {
            return "int8_t";
        }
        else if (bit_bound_ <= 16)
        {
            return "int16_t";
        }

        return "int32_t";
    }

    @Override
    public void addAnnotation(
            Context ctx,
            Annotation annotation)
    {
        super.addAnnotation(ctx, annotation);

        if (null != annotation && annotation.getName().equals(Annotation.bit_bound_str))
        {
            String error_prefix = "Error in enumeration " + getName() + ": @" + Annotation.bit_bound_str;
            String value = null;
            long bit_bound = 0;

            try
            {
                value = annotation.getValue();
                String literal = null == value ? "" : value.trim();
                bit_bound = Long.decode(null == ctx ? literal : ctx.evaluate_literal(literal));
            }
            catch (RuntimeGenerationException | NumberFormatException | ParseException ex)
            {
                throw new ParseException(null, error_prefix + " has an invalid value '" + value + "'.");
            }

            if (bit_bound < 1 || bit_bound > 32)
            {
                throw new ParseException(null, error_prefix + "(" + bit_bound +
                        ") is out of range: an enumeration's bit bound must be between 1 and 32.");
            }

            bit_bound_ = (int)bit_bound;

            for (Member member : getMembers())
            {
                check_value_fits_bit_bound(member.getName(), ((EnumMember)member).getValue());
            }
        }
    }

    /*!
     * @brief Checks that a literal value fits in the @bit_bound of this enumeration: the range of a signed integer of
     * that many bits (e.g. [-16, 15] for 5 bits), which for 8, 16 and 32 bits is the one of the signed integer type
     * that holds the values. XTypes 1.3 does not give it explicitly, but describes the values as signed integers of
     * that many bits (7.5.2.11.9: "Enumerated types shall be implicitly converted to any signed integer type having
     * at least as many bits as the enumerated type's @bit_bound").
     */
    private void check_value_fits_bit_bound(
            String member_name,
            long value)
    {
        long max_value = (1L << (bit_bound_ - 1)) - 1;
        long min_value = -max_value - 1;

        if (value < min_value || value > max_value)
        {
            throw new ParseException(null, "Error in member " + member_name + ": value " + value +
                    " does not fit in enumeration " + getName() + " with @" + Annotation.bit_bound_str + "(" +
                    bit_bound_ + "), whose values must be between " + min_value + " and " + max_value + ".");
        }
    }

    private int bit_bound_ = 32;

    private long next_value_ = 0;

    private Set<Long> used_values_ = new HashSet<Long>();

}
